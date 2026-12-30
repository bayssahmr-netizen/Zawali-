const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_zawali_001";
const ADMIN_EMAIL = "bayssahmr@gmail.com";
const USER_UID = "visitor_user_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function validCarPayload(overrides = {}) {
  const ts = nowPast(5000);
  return {
    brand: "Nissan",
    model: "Sunny",
    year: 2014,
    priceDzd: 2250000,
    mileageKm: 326000,
    fuelType: "essence",
    transmission: "manual",
    condition: "good",
    status: "available",
    published: true,
    description: "سيارة نيسان صاني بحالة جيدة ومحرك نظيف",
    photos: ["res://img_nissan_sunny_ref"],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validSellRequestPayload(overrides = {}) {
  const ts = nowPast(5000);
  return {
    ownerName: "أحمد بن علي",
    ownerPhone: "0659811784",
    brand: "Nissan",
    model: "Sunny",
    year: 2014,
    askingPriceDzd: 2250000,
    mileageKm: 326000,
    fuelType: "essence",
    transmission: "manual",
    condition: "good",
    description: "إعلان أولي مبدئي بانتظار تأكيد الإدارة",
    photos: ["res://img_nissan_sunny_ref"],
    acceptedTerms: true,
    status: "pending_review",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validInquiryPayload(overrides = {}) {
  const ts = nowPast(5000);
  return {
    customerName: "كريم منصور",
    customerPhone: "0550123456",
    inquiryType: "viewing",
    message: "أرغب في معاينة السيارة هذا الأسبوع",
    status: "new",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// 1. Cars Collection — Public browsing vs Admin CRUD
test("Cars: visitors can read/list only published cars; cannot read hidden or mutate", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("cars").doc("car_pub_1").set(validCarPayload({ published: true }));
    await db.collection("cars").doc("car_hid_1").set(validCarPayload({ published: false }));
  });

  const visitorDb = testEnv.unauthenticatedContext().firestore();

  // Matches Kotlin query: db.collection("cars").whereEqualTo("published", true)
  await assertSucceeds(visitorDb.collection("cars").where("published", "==", true).get());
  await assertSucceeds(visitorDb.collection("cars").doc("car_pub_1").get());

  // Hidden car read & unfiltered list must fail for visitors
  await assertFails(visitorDb.collection("cars").doc("car_hid_1").get());
  await assertFails(visitorDb.collection("cars").get());

  // Visitors cannot create, update, or delete cars
  await assertFails(visitorDb.collection("cars").doc("car_hack").set(validCarPayload()));
  await assertFails(visitorDb.collection("cars").doc("car_pub_1").update({ priceDzd: 100 }));
  await assertFails(visitorDb.collection("cars").doc("car_pub_1").delete());
});

test("Cars: verified admin can create, list all, partially update, and delete; rejects invalid payloads", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("cars").doc("car_nissan_1").set(validCarPayload()));
  await assertSucceeds(adminDb.collection("cars").get());

  // Partial update mirroring Kotlin CarRepository.updateCar
  await assertSucceeds(
    adminDb.collection("cars").doc("car_nissan_1").update({
      priceDzd: 2150000,
      status: "reserved",
      updatedAt: nowPast(1000),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    adminDb.collection("cars").doc("car_nissan_1").update({
      isVerified: true,
      updatedAt: nowPast(500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    adminDb.collection("cars").doc("car_nissan_1").update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Reject @DocumentId 'id' key inside payload
  await assertFails(
    adminDb.collection("cars").doc("car_with_id").set(validCarPayload({ id: "car_with_id" }))
  );

  // Reject future timestamp
  await assertFails(
    adminDb.collection("cars").doc("car_future").set(
      validCarPayload({ createdAt: new Date(Date.now() + 60000) })
    )
  );

  await assertSucceeds(adminDb.collection("cars").doc("car_nissan_1").delete());
});

// 2. Email Spoofing & Non-Admin Defense
test("Security: spoofed unverified admin email & non-admin user are blocked from admin writes", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const regularUserDb = testEnv
    .authenticatedContext(USER_UID, { email: "random@gmail.com", email_verified: true })
    .firestore();

  await assertFails(spoofedDb.collection("cars").doc("car_spoof").set(validCarPayload()));
  await assertFails(regularUserDb.collection("cars").doc("car_user").set(validCarPayload()));
  await assertFails(regularUserDb.collection("sell_requests").get());
  await assertFails(regularUserDb.collection("inquiries").get());
  await assertFails(
    regularUserDb.collection("admins").doc(USER_UID).set({
      email: "random@gmail.com",
      displayName: "Self Escalation",
      createdAt: nowPast(1000),
    })
  );
});

// 3. Sell Requests — Public submit pending_review only; Admin-only PII read & review
test("SellRequests: visitor can create pending_review only; cannot read PII or self-approve", async () => {
  const visitorDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Valid visitor submission succeeds
  await assertSucceeds(
    visitorDb.collection("sell_requests").doc("req_1").set(validSellRequestPayload())
  );

  // Visitor cannot self-approve or skip acceptedTerms
  await assertFails(
    visitorDb.collection("sell_requests").doc("req_bad1").set(
      validSellRequestPayload({ status: "approved" })
    )
  );
  await assertFails(
    visitorDb.collection("sell_requests").doc("req_bad2").set(
      validSellRequestPayload({ acceptedTerms: false })
    )
  );

  // Visitor cannot read or list sell_requests (PII protection)
  await assertFails(visitorDb.collection("sell_requests").doc("req_1").get());
  await assertFails(visitorDb.collection("sell_requests").get());

  // Admin can list, review, and approve sell_requests
  await assertSucceeds(adminDb.collection("sell_requests").get());
  await assertSucceeds(
    adminDb.collection("sell_requests").doc("req_1").update({
      status: "approved",
      publishedCarId: "car_published_1",
      updatedAt: nowPast(1000),
    })
  );
});

// 4. Inquiries — Public create (car reference verified if present); Admin-only PII read & follow-up
test("Inquiries: visitor creates valid car or general inquiry; admin manages follow-up status", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("cars").doc("car_live_1").set(validCarPayload());
  });

  const visitorDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // General inquiry without carId succeeds
  await assertSucceeds(
    visitorDb.collection("inquiries").doc("inq_gen_1").set(
      validInquiryPayload({ inquiryType: "general" })
    )
  );

  // Car viewing inquiry referencing existing car succeeds
  await assertSucceeds(
    visitorDb.collection("inquiries").doc("inq_car_1").set(
      validInquiryPayload({ carId: "car_live_1", carTitle: "Nissan Sunny 2014" })
    )
  );

  // Car inquiry referencing non-existent car fails (Global Consistency Invariant)
  await assertFails(
    visitorDb.collection("inquiries").doc("inq_orphan").set(
      validInquiryPayload({ carId: "non_existent_car" })
    )
  );

  // Visitor cannot read inquiries PII
  await assertFails(visitorDb.collection("inquiries").doc("inq_car_1").get());
  await assertFails(visitorDb.collection("inquiries").get());

  // Admin can read & update status
  await assertSucceeds(adminDb.collection("inquiries").get());
  await assertSucceeds(
    adminDb.collection("inquiries").doc("inq_car_1").update({
      status: "contacted",
      adminNotes: "تم الاتصال بالزبون وتحديد موعد المعاينة",
      updatedAt: nowPast(1000),
    })
  );
});

// 5. Store Settings — Public get 'main', Admin-only write
test("StoreSettings: public can read main doc only; admin can update; delete blocked", async () => {
  const visitorDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const settingsPayload = {
    storeName: "ZAWALI AUTO",
    phoneNumber: "",
    whatsappNumber: "",
    email: "zawaliauto1@gmail.com",
    facebookUrl: "https://www.facebook.com/Zawaliauto",
    aboutDescription: "معرض وساطة وتسويق السيارات المستعملة في الجزائر",
    updatedAt: nowPast(2000),
  };

  // Visitor cannot write settings
  await assertFails(visitorDb.collection("store_settings").doc("main").set(settingsPayload));

  // Admin creates and updates main settings
  await assertSucceeds(adminDb.collection("store_settings").doc("main").set(settingsPayload));
  await assertSucceeds(visitorDb.collection("store_settings").doc("main").get());
  await assertFails(visitorDb.collection("store_settings").get());

  await assertSucceeds(
    adminDb.collection("store_settings").doc("main").update({
      phoneNumber: "0659811784",
      whatsappNumber: "213659811784",
      updatedAt: nowPast(1000),
    })
  );

  // Even admin cannot delete main settings
  await assertFails(adminDb.collection("store_settings").doc("main").delete());
});

// 6. Facebook Import Provenance & Availability Confirmation
test("Cars: Facebook imported drafts support provenance fields, remain hidden until confirmed, reject invalid source", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const visitorDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    adminDb.collection("cars").doc("car_fb_1").set(
      validCarPayload({
        published: false,
        availabilityConfirmed: false,
        facebookPostUrl: "https://www.facebook.com/Zawaliauto/posts/123456789",
        facebookPostDate: "2026-12-20",
        publishedPhone: "0659811784",
        importSource: "facebook_url",
        dedupeKey: "fb:https://www.facebook.com/zawaliauto/posts/123456789",
      })
    )
  );

  // Hidden imported draft must NOT be readable by visitors before admin confirmation
  await assertFails(visitorDb.collection("cars").doc("car_fb_1").get());

  // Invalid importSource is rejected
  await assertFails(
    adminDb.collection("cars").doc("car_fb_bad").set(
      validCarPayload({ importSource: "scraped_illegally" })
    )
  );

  // Admin confirms availability and publishes
  await assertSucceeds(
    adminDb.collection("cars").doc("car_fb_1").update({
      availabilityConfirmed: true,
      published: true,
      status: "available",
      updatedAt: nowPast(500),
    })
  );

  // Now visible to public visitors
  await assertSucceeds(visitorDb.collection("cars").doc("car_fb_1").get());
});

// 7. Updated SellRequest (Description-first, no ownerName required, 6-8 photos) & Demo Listings
test("SellRequests & Demo Cars: visitor submits without ownerName with 6 photos; admin manages demo cars", async () => {
  const visitorDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const ts = nowPast(4000);
  const sixPhotos = [
    "res://img_demo_dacia_logan",
    "res://img_detail_interior_cockpit",
    "res://img_detail_engine_bay",
    "res://img_detail_cabin_rear",
    "res://img_detail_dashboard_cluster",
    "res://img_detail_alloy_wheel",
  ];

  // Visitor submits sell request with description and 6 photos, without ownerName
  await assertSucceeds(
    visitorDb.collection("sell_requests").doc("req_desc_only").set({
      brand: "Dacia",
      model: "Logan",
      year: 2013,
      askingPriceDzd: 1450000,
      mileageKm: 290000,
      fuelType: "gpl",
      transmission: "manual",
      condition: "good",
      description: "سيارة داسيا لوغان نظيفة ماشية 290 الف بغاز سيرغاز وإطارات جديدة",
      photos: sixPhotos,
      acceptedTerms: true,
      status: "pending_review",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject more than 8 photos
  await assertFails(
    visitorDb.collection("sell_requests").doc("req_too_many_photos").set({
      brand: "Dacia",
      model: "Logan",
      year: 2013,
      askingPriceDzd: 1450000,
      mileageKm: 290000,
      fuelType: "gpl",
      transmission: "manual",
      condition: "good",
      description: "وصف كامل للسيارة مع صور زائدة",
      photos: [...sixPhotos, "p7", "p8", "p9"],
      acceptedTerms: true,
      status: "pending_review",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can approve sell request that omitted ownerName/ownerPhone
  await assertSucceeds(
    adminDb.collection("sell_requests").doc("req_desc_only").update({
      status: "approved",
      publishedCarId: "car_from_req",
      updatedAt: nowPast(1000),
    })
  );

  // Admin seeds demo listing and converts it to a real verified car
  await assertSucceeds(
    adminDb.collection("cars").doc("demo_dacia_logan").set(
      validCarPayload({
        demoListing: true,
        availabilityConfirmed: false,
        photos: sixPhotos,
      })
    )
  );
  await assertSucceeds(
    adminDb.collection("cars").doc("demo_dacia_logan").update({
      demoListing: false,
      availabilityConfirmed: true,
      updatedAt: nowPast(500),
    })
  );
});


