const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/toys`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/categories`).doc("cat_1").set({
      userId: ALICE_UID,
      name: "Dolls",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: prevents role self-escalation and email spoofing", async () => {
  const now = new Date(Date.now() - 1000);

  // Regular user cannot self-assign ADMIN role
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified spoofed admin email cannot create ADMIN profile
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: "kundecorate@gmail.com",
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.doc("users/spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoof",
      email: "kundecorate@gmail.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unactivated user CANNOT self-provision ORDER_MANAGER without an activation code
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bootstrapped Admin email WITH email_verified == true CAN create ADMIN profile
  const founderDb = testEnv
    .authenticatedContext("founder_uid", {
      email: "kundecorate@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    founderDb.doc("users/founder_uid").set({
      userId: "founder_uid",
      displayName: "Founder Admin",
      email: "kundecorate@gmail.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    founderDb.doc("users/founder_uid").update({
      role: "ORDER_MANAGER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Materials & Toys: Kotlin-mirrored create, regex validation, and cross-user isolation", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Category
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("cat_1").set({
      userId: ALICE_UID,
      name: "Amigurumi Dolls",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Material
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/materials`).doc("mat_1").set({
      userId: ALICE_UID,
      colourName: "Warm Coral",
      colourCode: "#F97316",
      gramsUsed: 45.5,
      amountPerGram: 2.0,
      totalCost: 91.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Toy (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/toys`).doc("toy_1").set({
      userId: ALICE_UID,
      toyName: "Coral Bunny",
      toyCode: "TOY01A",
      price: 450.0,
      height: 18.0,
      heightUnit: "cm",
      width: 10.0,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Amigurumi Dolls",
      materialsUsed: [
        {
          materialId: "mat_1",
          colourName: "Warm Coral",
          colourCode: "#F97316",
          gramsUsed: 45.5,
          amountPerGram: 2.0,
          totalCost: 91.0,
        },
      ],
      totalMaterialCost: 91.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject lowercase toyCode
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/toys`).doc("toy_bad").set({
      userId: ALICE_UID,
      toyName: "Bad Code",
      toyCode: "toy01a",
      price: 450.0,
      height: 18.0,
      heightUnit: "cm",
      width: 10.0,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Amigurumi Dolls",
      materialsUsed: [],
      totalMaterialCost: 0.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject @DocumentId `id` key in payload or ghost field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/toys`).doc("toy_ghost").set({
      id: "toy_ghost",
      userId: ALICE_UID,
      toyName: "Ghost",
      toyCode: "TOY02B",
      price: 300.0,
      height: 12.0,
      heightUnit: "cm",
      width: 8.0,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Amigurumi Dolls",
      materialsUsed: [],
      totalMaterialCost: 0.0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation: Bob cannot read Alice's toy
  await assertFails(bobDb.collection(`users/${ALICE_UID}/toys`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/toys/toy_1`).get());
});

test("Artisans: enforces PAN, IFSC, and 10-digit mobile regex + PII isolation", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").set({
      userId: ALICE_UID,
      artisanName: "Fatima Begum",
      mobileNo: "9876543210",
      itsNo: "ITS30495812",
      panNo: "ABCDE1234F",
      aadharNumber: "123456789012",
      accountHolderName: "Fatima Begum",
      bankName: "State Bank of India",
      accountNo: "123456789012",
      branch: "Pune Main",
      ifscCode: "SBIN0001234",
      backupContactName: "Zainab",
      backupContactNumber: "9123456780",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Toggling active status succeeds; non-boolean active fails
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      active: "yes",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid Aadhar (non-12-digit or non-numeric) fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      aadharNumber: "12345",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      aadharNumber: "12345678901A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid pre-1970 negative and post-1970 positive dobMillis succeed; future or non-int dobMillis fail
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      dobMillis: -315619200000, // 1960-01-01T00:00:00Z
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      dobMillis: 642729600000, // 1990-05-15T00:00:00Z
      updatedAt: new Date(Date.now() - 1200),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      dobMillis: "1990-05-15",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_1").update({
      dobMillis: Date.now() + 7 * 86400000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid warasMillis (past, future Hijri year, null, and full update payload) succeed; non-int warasMillis fails
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_with_waras").set({
      userId: ALICE_UID,
      artisanName: "Amina Bohra",
      mobileNo: "9876543211",
      dobMillis: 642729600000,
      warasMillis: 642729600000,
      itsNo: "30456789",
      panNo: "ABCDE1234F",
      aadharNumber: "123456789012",
      accountHolderName: "Amina Bohra",
      bankName: "SBI",
      accountNo: "123456789012",
      branch: "Pune",
      ifscCode: "SBIN0001234",
      backupContactName: "Zainab",
      backupContactNumber: "9123456780",
      artisanEmail: "",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_with_waras").update({
      artisanName: "Amina Bohra Updated",
      mobileNo: "9876543211",
      dobMillis: 642729600000,
      warasMillis: 1813017600000, // 2027-06-15T00:00:00Z (future Fatimi year)
      itsNo: "30456789",
      panNo: "ABCDE1234F",
      aadharNumber: "123456789012",
      accountHolderName: "Amina Bohra",
      bankName: "SBI",
      accountNo: "123456789012",
      branch: "Pune",
      ifscCode: "SBIN0001234",
      backupContactName: "Zainab",
      backupContactNumber: "9123456780",
      artisanEmail: "",
      active: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_with_waras").update({
      warasMillis: null,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_with_waras").update({
      warasMillis: "1448-01-01",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Invalid PAN fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_bad_pan").set({
      userId: ALICE_UID,
      artisanName: "Test",
      mobileNo: "9876543210",
      itsNo: "ITS1",
      panNo: "INVALIDPAN",
      aadharNumber: "123456789012",
      accountHolderName: "Test",
      bankName: "SBI",
      accountNo: "123456789",
      branch: "Main",
      ifscCode: "SBIN0001234",
      backupContactName: "Backup",
      backupContactNumber: "9123456780",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's artisan PII
  await assertFails(bobDb.doc(`users/${ALICE_UID}/artisans/art_1`).get());
});

test("Orders, Assignments & Dispatches: enforces quantity bounds and terminal locking", async () => {
  const now = new Date(Date.now() - 5000);
  const orderDate = Date.now() - 86400000;
  const dispatchDue = Date.now() + 86400000 * 5;
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/toys/toy_1`).set({
      userId: ALICE_UID,
      toyName: "Bunny",
      toyCode: "BUN01",
      price: 500,
      height: 15,
      heightUnit: "cm",
      width: 10,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${ALICE_UID}/artisans/art_1`).set({
      userId: ALICE_UID,
      artisanName: "Amina",
      mobileNo: "9876543210",
      itsNo: "ITS1001",
      panNo: "ABCDE1234F",
      accountHolderName: "Amina",
      bankName: "HDFC",
      accountNo: "1234567890",
      branch: "Surat",
      ifscCode: "HDFC0001234",
      backupContactName: "Sara",
      backupContactNumber: "9876543211",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Create order
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).set({
      userId: ALICE_UID,
      orderCode: "ORD-20261125-001",
      orderDateMillis: orderDate,
      toyId: "toy_1",
      toyName: "Bunny",
      toyCode: "BUN01",
      categoryName: "Dolls",
      unitPrice: 500,
      quantity: 20,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Assignment
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/assignments/asg_1`).set({
      userId: ALICE_UID,
      artisanOrderDateMillis: orderDate,
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyId: "toy_1",
      toyName: "Bunny",
      categoryName: "Dolls",
      artisanId: "art_1",
      artisanName: "Amina",
      qtyAssigned: 20,
      completedQty: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Update order assignedQty -> IN_PRODUCTION
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      assignedQty: 20,
      status: "IN_PRODUCTION",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Over-assignment (> quantity) fails
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      assignedQty: 25,
      status: "IN_PRODUCTION",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Dispatch record with courierCharges
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dispatches/dsp_1`).set({
      userId: ALICE_UID,
      dispatchCode: "DSP-20261125-001",
      dispatchDateMillis: Date.now() - 1000,
      dispatchCity: "Mumbai",
      dispatchedBy: "Alice",
      bundleWeightKg: 2.5,
      courierCharges: 185.5,
      items: [
        {
          assignmentId: "asg_1",
          orderId: "ord_1",
          orderCode: "ORD-20261125-001",
          artisanId: "art_1",
          artisanName: "Amina",
          toyId: "toy_1",
          toyName: "Bunny",
          assignedQty: 20,
          completedQty: 20,
          balanceQty: 0,
        },
      ],
      totalCompletedQty: 20,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Negative courierCharges rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dispatches/dsp_bad_courier`).set({
      userId: ALICE_UID,
      dispatchCode: "DSP-20261125-002",
      dispatchDateMillis: Date.now() - 1000,
      dispatchCity: "Mumbai",
      dispatchedBy: "Alice",
      bundleWeightKg: 2.5,
      courierCharges: -50,
      items: [
        {
          assignmentId: "asg_1",
          orderId: "ord_1",
          orderCode: "ORD-20261125-001",
          artisanId: "art_1",
          artisanName: "Amina",
          toyId: "toy_1",
          toyName: "Bunny",
          assignedQty: 20,
          completedQty: 1,
          balanceQty: 19,
        },
      ],
      totalCompletedQty: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Complete order -> DISPATCHED (terminal state)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      dispatchedQty: 20,
      status: "DISPATCHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-admin cannot mutate DISPATCHED order
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      dispatchedQty: 10,
      status: "PARTIALLY_DISPATCHED",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/categories/future_cat`).set({
      userId: ALICE_UID,
      name: "Future",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Artisan payment collection against assignment
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/artisan_collections/col_1`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      amount: 250.0,
      collectionDateMillis: Date.now() - 1000,
      paymentMode: "UPI",
      remarks: "Advance yarn recovery",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/assignments/asg_1`).update({
      amountPaid: 250.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-positive collection amount rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/artisan_collections/col_bad`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      amount: 0,
      collectionDateMillis: Date.now() - 1000,
      paymentMode: "CASH",
      remarks: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Mother-Child Sync: pairing, scoped read, child collection PENDING_VERIFICATION & progress events", async () => {
  const now = new Date(Date.now() - 5000);
  const orderDate = Date.now() - 86400000;
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const childDb = testEnv.authenticatedContext(BOB_UID, { email: "amina@example.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/artisans/art_1`).set({
      userId: ALICE_UID,
      artisanName: "Amina",
      mobileNo: "9876543210",
      itsNo: "ITS1001",
      panNo: "ABCDE1234F",
      accountHolderName: "Amina",
      bankName: "HDFC",
      accountNo: "1234567890",
      branch: "Surat",
      ifscCode: "HDFC0001234",
      backupContactName: "Sara",
      backupContactNumber: "9876543211",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${ALICE_UID}/artisans/art_2`).set({
      userId: ALICE_UID,
      artisanName: "Fatima",
      mobileNo: "9876543222",
      itsNo: "ITS1002",
      panNo: "ABCDE1234G",
      accountHolderName: "Fatima",
      bankName: "SBI",
      accountNo: "1234567899",
      branch: "Pune",
      ifscCode: "SBIN0001234",
      backupContactName: "Zoya",
      backupContactNumber: "9876543223",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${ALICE_UID}/orders/ord_1`).set({
      userId: ALICE_UID,
      orderCode: "ORD-20261125-001",
      orderDateMillis: orderDate,
      toyId: "toy_1",
      toyName: "Bunny",
      toyCode: "BUN01",
      categoryName: "Dolls",
      unitPrice: 500,
      quantity: 10,
      assignedQty: 10,
      dispatchedQty: 0,
      desiredDispatchDateMillis: orderDate + 86400000 * 3,
      status: "IN_PRODUCTION",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${ALICE_UID}/assignments/asg_1`).set({
      userId: ALICE_UID,
      artisanOrderDateMillis: orderDate,
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyId: "toy_1",
      toyName: "Bunny",
      categoryName: "Dolls",
      artisanId: "art_1",
      artisanName: "Amina",
      qtyAssigned: 10,
      completedQty: 0,
      unitMaterialCost: 90,
      assignedMaterialCost: 900,
      amountPaid: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Mother generates pairing link code
  await assertSucceeds(
    aliceDb.doc("link_codes/CCAB12CD").set({
      code: "CCAB12CD",
      motherUid: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Child cannot list link_codes
  await assertFails(childDb.collection("link_codes").get());

  // Child pairs using valid code
  await assertSucceeds(
    childDb.doc(`artisan_sessions/${BOB_UID}`).set({
      childUid: BOB_UID,
      motherUid: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      linkCode: "CCAB12CD",
      childEmail: "amina@example.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Child can read own scoped assignments and own artisan doc, NOT other artisans
  await assertSucceeds(
    childDb.collection(`users/${ALICE_UID}/assignments`).where("artisanId", "==", "art_1").get()
  );
  await assertSucceeds(childDb.doc(`users/${ALICE_UID}/artisans/art_1`).get());
  await assertFails(childDb.doc(`users/${ALICE_UID}/artisans/art_2`).get());
  await assertFails(childDb.collection(`users/${ALICE_UID}/artisans`).get());

  // Child cannot submit VERIFIED collection directly
  await assertFails(
    childDb.doc(`users/${ALICE_UID}/artisan_collections/col_spoof`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      amount: 300.0,
      collectionDateMillis: Date.now() - 1000,
      paymentMode: "UPI",
      remarks: "Self-verified attempt",
      verificationStatus: "VERIFIED",
      submittedByRole: "ARTISAN",
      submittedByUid: BOB_UID,
      verifiedByUid: "",
      verifiedAtMillis: 0,
      verificationNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Child CAN submit PENDING_VERIFICATION collection
  await assertSucceeds(
    childDb.doc(`users/${ALICE_UID}/artisan_collections/col_child`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      amount: 300.0,
      collectionDateMillis: Date.now() - 1000,
      paymentMode: "UPI",
      remarks: "Paid via UPI ref 1234",
      verificationStatus: "PENDING_VERIFICATION",
      submittedByRole: "ARTISAN",
      submittedByUid: BOB_UID,
      verifiedByUid: "",
      verifiedAtMillis: 0,
      verificationNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Child cannot verify own collection, Mother owner/Admin can
  await assertFails(
    childDb.doc(`users/${ALICE_UID}/artisan_collections/col_child`).update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/artisan_collections/col_child`).update({
      verificationStatus: "VERIFIED",
      verifiedByUid: ALICE_UID,
      verifiedAtMillis: Date.now() - 200,
      verificationNote: "Confirmed in bank statement",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Child can submit progress event
  await assertSucceeds(
    childDb.doc(`users/${ALICE_UID}/artisan_progress_events/evt_1`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      qtyCompletedDelta: 4,
      note: "4 dolls stuffed and ready",
      status: "PENDING_REVIEW",
      submittedByUid: BOB_UID,
      reportedAtMillis: Date.now() - 500,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mother creates DispatchReminder for assignment; linked Child can list/read ONLY own, and CANNOT create/update/delete
  const dispatchDay = orderDate + 86400000 * 5;
  const activeFrom = dispatchDay - 86400000 * 3;
  const activeUntil = dispatchDay + 86399999;

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dispatch_reminders/asg_1`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      pendingQty: 10,
      dispatchDateMillis: dispatchDay,
      activeFromMillis: activeFrom,
      activeUntilMillis: activeUntil,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    childDb.collection(`users/${ALICE_UID}/dispatch_reminders`).where("artisanId", "==", "art_1").get()
  );
  await assertFails(
    childDb.collection(`users/${ALICE_UID}/dispatch_reminders`).where("artisanId", "==", "art_2").get()
  );
  await assertFails(
    childDb.doc(`users/${ALICE_UID}/dispatch_reminders/asg_1`).update({
      pendingQty: 0,
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    childDb.doc(`users/${ALICE_UID}/dispatch_reminders/asg_1`).delete()
  );
  await assertFails(
    childDb.doc(`users/${ALICE_UID}/dispatch_reminders/asg_new`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_new",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      pendingQty: 5,
      dispatchDateMillis: dispatchDay,
      activeFromMillis: activeFrom,
      activeUntilMillis: activeUntil,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin updates order/assignment dispatch schedule & reminder, then removes upon dispatch completion
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "kundecorate@gmail.com", email_verified: true })
    .firestore();
  await assertSucceeds(
    adminDb.doc(`users/${ALICE_UID}/assignments/asg_1`).update({
      toyName: "Bunny",
      categoryName: "Dolls",
      desiredDispatchDateMillis: dispatchDay + 86400000,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dispatch_reminders/asg_1`).update({
      dispatchDateMillis: dispatchDay + 86400000,
      activeFromMillis: activeFrom + 86400000,
      activeUntilMillis: activeUntil + 86400000,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/dispatch_reminders/asg_1`).delete());

  // Child CANNOT verify/acknowledge own progress event; Admin CAN verify (ACKNOWLEDGED) or dismiss (DISMISSED)
  await assertFails(
    childDb.doc(`users/${ALICE_UID}/artisan_progress_events/evt_1`).update({
      status: "ACKNOWLEDGED",
      updatedAt: new Date(Date.now() - 150),
    })
  );
  await assertSucceeds(
    adminDb.doc(`users/${ALICE_UID}/artisan_progress_events/evt_1`).update({
      status: "ACKNOWLEDGED",
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Admin can also verify/reject a Child payment collection and update assignment amountPaid
  await assertSucceeds(
    childDb.doc(`users/${ALICE_UID}/artisan_collections/col_child_2`).set({
      userId: ALICE_UID,
      artisanId: "art_1",
      artisanName: "Amina",
      assignmentId: "asg_1",
      orderId: "ord_1",
      orderCode: "ORD-20261125-001",
      toyName: "Bunny",
      amount: 150.0,
      collectionDateMillis: Date.now() - 1000,
      paymentMode: "CASH",
      remarks: "Cash handed over",
      verificationStatus: "PENDING_VERIFICATION",
      submittedByRole: "ARTISAN",
      submittedByUid: BOB_UID,
      verifiedByUid: "",
      verifiedAtMillis: 0,
      verificationNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.doc(`users/${ALICE_UID}/artisan_collections/col_child_2`).update({
      verificationStatus: "VERIFIED",
      verifiedByUid: ADMIN_UID,
      verifiedAtMillis: Date.now() - 100,
      verificationNote: "Verified by Admin",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(
    adminDb.doc(`users/${ALICE_UID}/assignments/asg_1`).update({
      amountPaid: 150.0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Mother App Admin & Order Manager Rules: allows Order Manager typo fixes on non-dispatched orders, Dispatcher blocked, Dispatched override Admin-only", async () => {
  const now = new Date(Date.now() - 5000);
  const orderDate = Date.now() - 86400000 * 2;
  const dispatchDue = Date.now() + 86400000 * 5;
  const orderMgrDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "manager@example.com", email_verified: true })
    .firestore();
  const dispatcherDb = testEnv
    .authenticatedContext(BOB_UID, { email: "dispatcher@example.com", email_verified: true })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "kundecorate@gmail.com", email_verified: true })
    .firestore();
  const promotedAdminUid = "promoted_admin_uid";
  const promotedAdminDb = testEnv
    .authenticatedContext(promotedAdminUid, { email: "lead@example.com", email_verified: true })
    .firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Order Manager",
      email: "manager@example.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${BOB_UID}`).set({
      userId: BOB_UID,
      displayName: "Dispatcher",
      email: "dispatcher@example.com",
      role: "DISPATCHER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${promotedAdminUid}`).set({
      userId: promotedAdminUid,
      displayName: "Team Admin",
      email: "lead@example.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${ALICE_UID}/toys/toy_1`).set({
      userId: ALICE_UID,
      toyName: "Bunny",
      toyCode: "BUN01",
      price: 500,
      height: 15,
      heightUnit: "cm",
      width: 10,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${ALICE_UID}/toys/toy_2`).set({
      userId: ALICE_UID,
      toyName: "Bear",
      toyCode: "BEA01",
      price: 600,
      height: 18,
      heightUnit: "cm",
      width: 12,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${BOB_UID}/toys/toy_1`).set({
      userId: BOB_UID,
      toyName: "Bunny",
      toyCode: "BUN01",
      price: 500,
      height: 15,
      heightUnit: "cm",
      width: 10,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${BOB_UID}/orders/ord_bob`).set({
      userId: BOB_UID,
      orderCode: "ORD-20261125-050",
      orderDateMillis: orderDate,
      toyId: "toy_1",
      toyName: "Bunny",
      toyCode: "BUN01",
      categoryName: "Dolls",
      unitPrice: 500,
      quantity: 5,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Dispatcher cannot create, edit, or delete orders
  await assertFails(
    dispatcherDb.doc(`users/${BOB_UID}/orders/ord_disp`).set({
      userId: BOB_UID,
      orderCode: "ORD-20261125-099",
      orderDateMillis: orderDate,
      toyId: "toy_1",
      toyName: "Bunny",
      toyCode: "BUN01",
      categoryName: "Dolls",
      unitPrice: 500,
      quantity: 5,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    dispatcherDb.doc(`users/${BOB_UID}/orders/ord_bob`).update({
      quantity: 8,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(dispatcherDb.doc(`users/${BOB_UID}/orders/ord_bob`).delete());

  // Order Manager CAN create order, fix typing mistake (toy, quantity, dispatch date), and delete mistaken non-dispatched order
  await assertSucceeds(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_typo`).set({
      userId: ALICE_UID,
      orderCode: "ORD-20261125-002",
      orderDateMillis: orderDate,
      toyId: "toy_1",
      toyName: "Bunny",
      toyCode: "BUN01",
      categoryName: "Dolls",
      unitPrice: 500,
      quantity: 100,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_typo`).update({
      toyId: "toy_2",
      toyName: "Bear",
      toyCode: "BEA01",
      unitPrice: 600,
      quantity: 12,
      desiredDispatchDateMillis: dispatchDue + 86400000,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertSucceeds(orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_typo`).delete());

  // Create main order for production + dispatch safeguard checks
  await assertSucceeds(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).set({
      userId: ALICE_UID,
      orderCode: "ORD-20261125-001",
      orderDateMillis: orderDate,
      toyId: "toy_1",
      toyName: "Bunny",
      toyCode: "BUN01",
      categoryName: "Dolls",
      unitPrice: 500,
      quantity: 10,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Order Manager assigns 10 pcs -> status becomes PARTIALLY_ASSIGNED/IN_PRODUCTION
  await assertSucceeds(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      assignedQty: 10,
      status: "IN_PRODUCTION",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Integrity: neither Order Manager nor Admin can change toyId once assignedQty > 0 or shrink quantity < assignedQty
  await assertFails(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      toyId: "toy_2",
      toyName: "Bear",
      toyCode: "BEA01",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertFails(
    adminDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      toyId: "toy_2",
      toyName: "Bear",
      toyCode: "BEA01",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertFails(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      quantity: 8,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Mark order DISPATCHED -> Order Manager CANNOT edit or delete DISPATCHED order, whereas Promoted Admin CAN
  await assertSucceeds(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      dispatchedQty: 10,
      status: "DISPATCHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      quantity: 12,
      status: "PARTIALLY_DISPATCHED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(orderMgrDb.doc(`users/${ALICE_UID}/orders/ord_1`).delete());

  await assertSucceeds(
    promotedAdminDb.doc(`users/${ALICE_UID}/orders/ord_1`).update({
      quantity: 12,
      status: "PARTIALLY_DISPATCHED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(promotedAdminDb.doc(`users/${ALICE_UID}/orders/ord_1`).delete());
});

test("Shared Foundation Workspace & Admin Organization-Wide CollectionGroup Access", async () => {
  const now = new Date(Date.now() - 5000);
  const orderDate = Date.now() - 86400000 * 2;
  const dispatchDue = Date.now() + 86400000 * 5;

  const mainAdminUid = "main_admin_uid";
  const secondAdminUid = "second_admin_uid";
  const orderMgrUid = "order_mgr_uid";
  const dispatcherUid = "dispatcher_uid";
  const childArtisanUid = "child_artisan_uid";

  const mainAdminDb = testEnv
    .authenticatedContext(mainAdminUid, { email: "kundecorate@gmail.com", email_verified: true })
    .firestore();
  const secondAdminDb = testEnv
    .authenticatedContext(secondAdminUid, { email: "admin2@example.com", email_verified: true })
    .firestore();
  const orderMgrDb = testEnv
    .authenticatedContext(orderMgrUid, { email: "manager@example.com", email_verified: true })
    .firestore();
  const dispatcherDb = testEnv
    .authenticatedContext(dispatcherUid, { email: "dispatcher@example.com", email_verified: true })
    .firestore();
  const childDb = testEnv
    .authenticatedContext(childArtisanUid, { email: "amina@example.com", email_verified: true })
    .firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${mainAdminUid}`).set({
      userId: mainAdminUid,
      displayName: "Main Admin",
      email: "kundecorate@gmail.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${secondAdminUid}`).set({
      userId: secondAdminUid,
      displayName: "Co-Admin",
      email: "admin2@example.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${orderMgrUid}`).set({
      userId: orderMgrUid,
      displayName: "Meera",
      email: "manager@example.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${dispatcherUid}`).set({
      userId: dispatcherUid,
      displayName: "Ravi",
      email: "dispatcher@example.com",
      role: "DISPATCHER",
      createdAt: now,
      updatedAt: now,
    });
    // Edge case: child device also signed in with Google (has ORDER_MANAGER profile) + active artisan_session
    await db.doc(`users/${childArtisanUid}`).set({
      userId: childArtisanUid,
      displayName: "Amina Child",
      email: "amina@example.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`artisan_sessions/${childArtisanUid}`).set({
      childUid: childArtisanUid,
      motherUid: mainAdminUid,
      artisanId: "art_shared",
      artisanName: "Amina",
      linkCode: "CCSHARED1",
      childEmail: "amina@example.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    });

    // Pre-existing legacy records stored directly under Order Manager, Dispatcher, and Co-Admin UIDs
    await db.doc(`users/${orderMgrUid}/orders/ord_legacy_mgr`).set({
      userId: orderMgrUid,
      orderCode: "ORD-20261124-001",
      orderDateMillis: orderDate,
      toyId: "toy_legacy",
      toyName: "Legacy Bunny",
      toyCode: "LEGBUN1",
      categoryName: "Dolls",
      unitPrice: 400,
      quantity: 10,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${dispatcherUid}/dispatches/dsp_legacy_disp`).set({
      userId: dispatcherUid,
      dispatchCode: "DSP-20261124-001",
      dispatchDateMillis: Date.now() - 2000,
      dispatchCity: "Surat",
      dispatchedBy: "Ravi",
      bundleWeightKg: 1.5,
      courierCharges: 120,
      items: [
        {
          assignmentId: "asg_legacy",
          orderId: "ord_legacy_mgr",
          orderCode: "ORD-20261124-001",
          artisanId: "art_legacy",
          artisanName: "Amina",
          toyId: "toy_legacy",
          toyName: "Legacy Bunny",
          assignedQty: 5,
          completedQty: 5,
          balanceQty: 0,
        },
      ],
      totalCompletedQty: 5,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${secondAdminUid}/toys/toy_other_admin`).set({
      userId: secondAdminUid,
      toyName: "CoAdmin Doll",
      toyCode: "COADM01",
      price: 550,
      height: 14,
      heightUnit: "cm",
      width: 9,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      recordedByUid: secondAdminUid,
      recordedByName: "Co-Admin",
      recordedByRole: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Only Admin can create/update app_config/workspace; team members can get it
  await assertFails(
    orderMgrDb.doc("app_config/workspace").set({
      ownerUid: orderMgrUid,
      ownerEmail: "manager@example.com",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    mainAdminDb.doc("app_config/workspace").set({
      ownerUid: mainAdminUid,
      ownerEmail: "kundecorate@gmail.com",
      updatedAt: now,
    })
  );
  await assertSucceeds(orderMgrDb.doc("app_config/workspace").get());
  await assertSucceeds(dispatcherDb.doc("app_config/workspace").get());

  // Order Manager records master data & order in the shared workspace with audit metadata
  await assertSucceeds(
    orderMgrDb.doc(`users/${mainAdminUid}/toys/toy_shared`).set({
      userId: mainAdminUid,
      toyName: "Shared Bear",
      toyCode: "SHBEAR1",
      price: 500,
      height: 16,
      heightUnit: "cm",
      width: 11,
      widthUnit: "cm",
      categoryId: "cat_shared",
      categoryName: "Bears",
      materialsUsed: [],
      totalMaterialCost: 0,
      recordedByUid: orderMgrUid,
      recordedByName: "Meera",
      recordedByRole: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    orderMgrDb.doc(`users/${mainAdminUid}/artisans/art_shared`).set({
      userId: mainAdminUid,
      artisanName: "Amina",
      mobileNo: "9876543210",
      itsNo: "ITS5001",
      panNo: "ABCDE1234F",
      accountHolderName: "Amina",
      bankName: "HDFC",
      accountNo: "1234567890",
      branch: "Surat",
      ifscCode: "HDFC0001234",
      backupContactName: "Sara",
      backupContactNumber: "9876543211",
      recordedByUid: orderMgrUid,
      recordedByName: "Meera",
      recordedByRole: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    orderMgrDb.doc(`users/${mainAdminUid}/orders/ord_shared`).set({
      userId: mainAdminUid,
      orderCode: "ORD-20261126-001",
      orderDateMillis: orderDate,
      toyId: "toy_shared",
      toyName: "Shared Bear",
      toyCode: "SHBEAR1",
      categoryName: "Bears",
      unitPrice: 500,
      quantity: 12,
      assignedQty: 0,
      dispatchedQty: 0,
      desiredDispatchDateMillis: dispatchDue,
      status: "PENDING",
      recordedByUid: orderMgrUid,
      recordedByName: "Meera",
      recordedByRole: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Dispatcher CAN read shared workspace and record a dispatch inside shared workspace,
  // but CANNOT create orders/toys or delete records in shared workspace
  await assertSucceeds(dispatcherDb.collection(`users/${mainAdminUid}/orders`).get());
  await assertSucceeds(
    dispatcherDb.doc(`users/${mainAdminUid}/dispatches/dsp_shared`).set({
      userId: mainAdminUid,
      dispatchCode: "DSP-20261126-001",
      dispatchDateMillis: Date.now() - 1000,
      dispatchCity: "Mumbai",
      dispatchedBy: "Ravi",
      bundleWeightKg: 2.0,
      courierCharges: 150,
      items: [
        {
          assignmentId: "asg_shared",
          orderId: "ord_shared",
          orderCode: "ORD-20261126-001",
          artisanId: "art_shared",
          artisanName: "Amina",
          toyId: "toy_shared",
          toyName: "Shared Bear",
          assignedQty: 6,
          completedQty: 6,
          balanceQty: 0,
        },
      ],
      totalCompletedQty: 6,
      recordedByUid: dispatcherUid,
      recordedByName: "Ravi",
      recordedByRole: "DISPATCHER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(dispatcherDb.doc(`users/${mainAdminUid}/orders/ord_shared`).delete());
  await assertFails(
    dispatcherDb.doc(`users/${mainAdminUid}/toys/toy_disp_bad`).set({
      userId: mainAdminUid,
      toyName: "Bad",
      toyCode: "BAD01",
      price: 100,
      height: 10,
      heightUnit: "cm",
      width: 5,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Active Child Artisan STILL blocked from shared team reads & collectionGroup queries
  await assertFails(childDb.collection(`users/${mainAdminUid}/orders`).get());
  await assertFails(childDb.collection(`users/${mainAdminUid}/artisans`).get());
  await assertFails(childDb.collectionGroup("orders").get());

  // Non-admin team members CANNOT run org-wide collectionGroup queries
  await assertFails(orderMgrDb.collectionGroup("orders").get());
  await assertFails(dispatcherDb.collectionGroup("dispatches").get());

  // Main Admin (kundecorate@gmail.com) & Co-Admin CAN list ALL org-wide records via collectionGroup
  const allOrdersSnap = await assertSucceeds(mainAdminDb.collectionGroup("orders").get());
  if (allOrdersSnap.size < 2) {
    throw new Error(`Expected >= 2 orders across workspaces, got ${allOrdersSnap.size}`);
  }
  const allToysSnap = await assertSucceeds(mainAdminDb.collectionGroup("toys").get());
  if (allToysSnap.size < 2) {
    throw new Error(`Expected >= 2 toys across workspaces, got ${allToysSnap.size}`);
  }
  const allDispatchesSnap = await assertSucceeds(mainAdminDb.collectionGroup("dispatches").get());
  if (allDispatchesSnap.size < 2) {
    throw new Error(`Expected >= 2 dispatches across workspaces, got ${allDispatchesSnap.size}`);
  }
  await assertSucceeds(secondAdminDb.collectionGroup("orders").get());

  // Main Admin can also edit/delete records created under another team member's UID
  await assertSucceeds(
    mainAdminDb.doc(`users/${orderMgrUid}/orders/ord_legacy_mgr`).update({
      quantity: 15,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(mainAdminDb.doc(`users/${dispatcherUid}/dispatches/dsp_legacy_disp`).delete());
  await assertSucceeds(mainAdminDb.doc(`users/${orderMgrUid}/orders/ord_legacy_mgr`).delete());
});

test("Material Calculations: validates positive toyQuantity, BOM items, team access, and cross-user isolation", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "kundecorate@gmail.com", email_verified: true })
    .firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/toys/toy_calc_1`).set({
      userId: ALICE_UID,
      toyName: "Teal Octopus",
      toyCode: "OCT01",
      price: 400,
      height: 12,
      heightUnit: "cm",
      width: 10,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Plushies",
      materialsUsed: [
        {
          materialId: "mat_1",
          colourName: "Ocean Teal",
          colourCode: "#0D9488",
          gramsUsed: 35.0,
          amountPerGram: 2.0,
          totalCost: 70.0,
        },
      ],
      totalMaterialCost: 70.0,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Unauthenticated blocked
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/material_calculations`).get());

  // Valid Material Calculation record succeeds
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/material_calculations/calc_1`).set({
      userId: ALICE_UID,
      toyId: "toy_calc_1",
      toyName: "Teal Octopus",
      toyCode: "OCT01",
      categoryName: "Plushies",
      toyQuantity: 10,
      items: [
        {
          materialId: "mat_1",
          colourName: "Ocean Teal",
          colourCode: "#0D9488",
          qtyPerToyGrams: 35.0,
          cumulativeTotalGrams: 350.0,
          divisor: 50.0,
          calculatedResult: 7.0,
        },
      ],
      totalCumulativeGrams: 350.0,
      calculatedAtMillis: Date.now() - 1000,
      recordedByUid: ALICE_UID,
      recordedByName: "Alice",
      recordedByRole: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject toyQuantity <= 0
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/material_calculations/calc_bad_qty`).set({
      userId: ALICE_UID,
      toyId: "toy_calc_1",
      toyName: "Teal Octopus",
      toyCode: "OCT01",
      categoryName: "Plushies",
      toyQuantity: 0,
      items: [
        {
          materialId: "mat_1",
          colourName: "Ocean Teal",
          colourCode: "#0D9488",
          qtyPerToyGrams: 35.0,
          cumulativeTotalGrams: 0.0,
          divisor: 10.0,
          calculatedResult: 0.0,
        },
      ],
      totalCumulativeGrams: 0.0,
      calculatedAtMillis: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/material_calculations/calc_ghost`).set({
      userId: ALICE_UID,
      toyId: "toy_calc_1",
      toyName: "Teal Octopus",
      toyCode: "OCT01",
      categoryName: "Plushies",
      toyQuantity: 5,
      items: [{ materialId: "mat_1" }],
      totalCumulativeGrams: 175.0,
      calculatedAtMillis: Date.now() - 1000,
      extraField: "hack",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read/write/delete denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/material_calculations`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/material_calculations/calc_1`).delete());

  // Owner list & Admin collectionGroup succeed
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/material_calculations`).get());
  await assertSucceeds(adminDb.collectionGroup("material_calculations").get());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/material_calculations/calc_1`).delete());
});

function sha256Hex(input) {
  return crypto.createHash("sha256").update(input, "utf8").digest("hex");
}

test("Role Activation Codes: Admin issuance, hashed storage, single-use atomic claim for ADMIN/ORDER_MANAGER/DISPATCHER, revocation, expiry & lockout", async () => {
  const now = new Date(Date.now() - 2000);
  const futureMillis = Date.now() + 3_600_000;
  const expiredMillis = Date.now() - 1000;

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "kundecorate@gmail.com",
      email_verified: true,
    })
    .firestore();
  const mgrDb = testEnv
    .authenticatedContext("new_mgr_uid", {
      email: "manager1@gmail.com",
      email_verified: true,
    })
    .firestore();
  const dispDb = testEnv
    .authenticatedContext("new_disp_uid", {
      email: "dispatch1@gmail.com",
      email_verified: true,
    })
    .firestore();
  const coAdminDb = testEnv
    .authenticatedContext("new_coadmin_uid", {
      email: "coadmin@gmail.com",
      email_verified: true,
    })
    .firestore();
  const wrongUserDb = testEnv
    .authenticatedContext("wrong_uid", {
      email: "intruder@gmail.com",
      email_verified: true,
    })
    .firestore();

  const mgrCodeHash = sha256Hex("ACMGR1111AAAA");
  const dispCodeHash = sha256Hex("ACDSP2222BBBB");
  const adminCodeHash = sha256Hex("ACADM3333CCCC");
  const revokedCodeHash = sha256Hex("ACREV4444DDDD");
  const expiredCodeHash = sha256Hex("ACEXP5555EEEE");

  // 1. Non-admin cannot generate or list activation codes
  await assertFails(
    mgrDb.doc(`role_activation_codes/${mgrCodeHash}`).set({
      codeHash: mgrCodeHash,
      codePreview: "AC-••••-••••-AAAA",
      role: "ORDER_MANAGER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: "new_mgr_uid",
      issuedByName: "Meera",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: futureMillis,
      note: "Mgr onboarding",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(mgrDb.collection("role_activation_codes").get());

  // Admin cannot create a code bound to a specific Gmail
  await assertFails(
    adminDb.doc(`role_activation_codes/${mgrCodeHash}`).set({
      codeHash: mgrCodeHash,
      codePreview: "AC-••••-••••-AAAA",
      role: "ORDER_MANAGER",
      status: "ACTIVE",
      assignedEmail: "manager1@gmail.com",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: futureMillis,
      note: "Mgr onboarding",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Admin generates unbound codes for ORDER_MANAGER, DISPATCHER, ADMIN, REVOKED, EXPIRED
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${mgrCodeHash}`).set({
      codeHash: mgrCodeHash,
      codePreview: "AC-••••-••••-AAAA",
      role: "ORDER_MANAGER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: futureMillis,
      note: "Mgr onboarding",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${dispCodeHash}`).set({
      codeHash: dispCodeHash,
      codePreview: "AC-••••-••••-BBBB",
      role: "DISPATCHER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: 0,
      note: "Dispatcher slot",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${adminCodeHash}`).set({
      codeHash: adminCodeHash,
      codePreview: "AC-••••-••••-CCCC",
      role: "ADMIN",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: futureMillis,
      note: "Co-Admin invite",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${revokedCodeHash}`).set({
      codeHash: revokedCodeHash,
      codePreview: "AC-••••-••••-DDDD",
      role: "ORDER_MANAGER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: 0,
      note: "To be revoked",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${expiredCodeHash}`).set({
      codeHash: expiredCodeHash,
      codePreview: "AC-••••-••••-EEEE",
      role: "DISPATCHER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: expiredMillis,
      note: "Already expired",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can list and revoke code
  await assertSucceeds(adminDb.collection("role_activation_codes").get());
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${revokedCodeHash}`).update({
      status: "REVOKED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 3. Reject role escalation, revoked, expired, non-atomic claim (codes verify role directly regardless of Gmail)

  // Role escalation: ORDER_MANAGER code used to create ADMIN profile MUST fail
  const escalateBatch = mgrDb.batch();
  escalateBatch.update(mgrDb.doc(`role_activation_codes/${mgrCodeHash}`), {
    status: "USED",
    usedByUid: "new_mgr_uid",
    usedByEmail: "manager1@gmail.com",
    usedAtMillis: Date.now() - 500,
    updatedAt: new Date(Date.now() - 500),
  });
  escalateBatch.set(mgrDb.doc("users/new_mgr_uid"), {
    userId: "new_mgr_uid",
    displayName: "Meera",
    email: "manager1@gmail.com",
    role: "ADMIN",
    activationCodeHash: mgrCodeHash,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(escalateBatch.commit());

  // Revoked code fails
  const revokedBatch = wrongUserDb.batch();
  revokedBatch.update(wrongUserDb.doc(`role_activation_codes/${revokedCodeHash}`), {
    status: "USED",
    usedByUid: "wrong_uid",
    usedByEmail: "intruder@gmail.com",
    usedAtMillis: Date.now() - 500,
    updatedAt: new Date(Date.now() - 500),
  });
  revokedBatch.set(wrongUserDb.doc("users/wrong_uid"), {
    userId: "wrong_uid",
    displayName: "Intruder",
    email: "intruder@gmail.com",
    role: "ORDER_MANAGER",
    activationCodeHash: revokedCodeHash,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(revokedBatch.commit());

  // Expired code fails
  const expiredBatch = wrongUserDb.batch();
  expiredBatch.update(wrongUserDb.doc(`role_activation_codes/${expiredCodeHash}`), {
    status: "USED",
    usedByUid: "wrong_uid",
    usedByEmail: "intruder@gmail.com",
    usedAtMillis: Date.now() - 500,
    updatedAt: new Date(Date.now() - 500),
  });
  expiredBatch.set(wrongUserDb.doc("users/wrong_uid"), {
    userId: "wrong_uid",
    displayName: "Intruder",
    email: "intruder@gmail.com",
    role: "DISPATCHER",
    activationCodeHash: expiredCodeHash,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(expiredBatch.commit());

  // Non-atomic claim without user doc fails
  await assertFails(
    mgrDb.doc(`role_activation_codes/${mgrCodeHash}`).update({
      status: "USED",
      usedByUid: "new_mgr_uid",
      usedByEmail: "manager1@gmail.com",
      usedAtMillis: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 4. Valid atomic activations succeed for ORDER_MANAGER, DISPATCHER, ADMIN
  const mgrBatch = mgrDb.batch();
  mgrBatch.update(mgrDb.doc(`role_activation_codes/${mgrCodeHash}`), {
    status: "USED",
    usedByUid: "new_mgr_uid",
    usedByEmail: "manager1@gmail.com",
    usedAtMillis: Date.now() - 500,
    updatedAt: new Date(Date.now() - 500),
  });
  mgrBatch.set(mgrDb.doc("users/new_mgr_uid"), {
    userId: "new_mgr_uid",
    displayName: "Meera Manager",
    email: "manager1@gmail.com",
    role: "ORDER_MANAGER",
    activationCodeHash: mgrCodeHash,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(mgrBatch.commit());

  const dispBatch = dispDb.batch();
  dispBatch.update(dispDb.doc(`role_activation_codes/${dispCodeHash}`), {
    status: "USED",
    usedByUid: "new_disp_uid",
    usedByEmail: "dispatch1@gmail.com",
    usedAtMillis: Date.now() - 500,
    updatedAt: new Date(Date.now() - 500),
  });
  dispBatch.set(dispDb.doc("users/new_disp_uid"), {
    userId: "new_disp_uid",
    displayName: "Ravi Dispatcher",
    email: "dispatch1@gmail.com",
    role: "DISPATCHER",
    activationCodeHash: dispCodeHash,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(dispBatch.commit());

  const adminBatch = coAdminDb.batch();
  adminBatch.update(coAdminDb.doc(`role_activation_codes/${adminCodeHash}`), {
    status: "USED",
    usedByUid: "new_coadmin_uid",
    usedByEmail: "coadmin@gmail.com",
    usedAtMillis: Date.now() - 500,
    updatedAt: new Date(Date.now() - 500),
  });
  adminBatch.set(coAdminDb.doc("users/new_coadmin_uid"), {
    userId: "new_coadmin_uid",
    displayName: "Co Admin",
    email: "coadmin@gmail.com",
    role: "ADMIN",
    activationCodeHash: adminCodeHash,
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(adminBatch.commit());

  // 5. Already-activated users cannot self-switch roles or probe codes
  await assertFails(
    dispDb.doc("users/new_disp_uid").update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(mgrDb.doc(`role_activation_codes/${dispCodeHash}`).get());

  // 6. Existing Mother user CANNOT pair as an Artisan Child Device (prevents manual role switch)
  await assertSucceeds(
    adminDb.doc("link_codes/CCART1234").set({
      code: "CCART1234",
      motherUid: ADMIN_UID,
      artisanId: "art_email_lock",
      artisanName: "Zainab",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    dispDb.doc("artisan_sessions/new_disp_uid").set({
      childUid: "new_disp_uid",
      motherUid: ADMIN_UID,
      artisanId: "art_email_lock",
      artisanName: "Zainab",
      linkCode: "CCART1234",
      childEmail: "dispatch1@gmail.com",
      active: true,
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Any authenticated Gmail with valid CC link code verifies directly as that Artisan via atomic claim
  const zainabDb = testEnv
    .authenticatedContext("zainab_uid", {
      email: "zainab.phone@gmail.com",
      email_verified: true,
    })
    .firestore();
  const zainabBatch = zainabDb.batch();
  zainabBatch.update(zainabDb.doc("link_codes/CCART1234"), {
    claimedByUid: "zainab_uid",
    updatedAt: new Date(Date.now() - 200),
  });
  zainabBatch.set(zainabDb.doc("artisan_sessions/zainab_uid"), {
    childUid: "zainab_uid",
    motherUid: ADMIN_UID,
    artisanId: "art_email_lock",
    artisanName: "Zainab",
    linkCode: "CCART1234",
    childEmail: "zainab.phone@gmail.com",
    active: true,
    createdAt: new Date(Date.now() - 200),
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(zainabBatch.commit());

  // Second unrelated Gmail CANNOT claim an Artisan code already linked to another account
  const otherArtisanDb = testEnv
    .authenticatedContext("other_artisan_uid", {
      email: "other@gmail.com",
      email_verified: true,
    })
    .firestore();
  const hijackBatch = otherArtisanDb.batch();
  hijackBatch.update(otherArtisanDb.doc("link_codes/CCART1234"), {
    claimedByUid: "other_artisan_uid",
    updatedAt: new Date(Date.now() - 100),
  });
  hijackBatch.set(otherArtisanDb.doc("artisan_sessions/other_artisan_uid"), {
    childUid: "other_artisan_uid",
    motherUid: ADMIN_UID,
    artisanId: "art_email_lock",
    artisanName: "Zainab",
    linkCode: "CCART1234",
    childEmail: "other@gmail.com",
    active: true,
    createdAt: new Date(Date.now() - 100),
    updatedAt: new Date(Date.now() - 100),
  });
  await assertFails(hijackBatch.commit());

  // 7. Backend rate-limit lockout blocks code lookup and cannot be self-cleared without valid activation
  const freshDispCodeHash = sha256Hex("ACNEW6666FFFF");
  await assertSucceeds(
    adminDb.doc(`role_activation_codes/${freshDispCodeHash}`).set({
      codeHash: freshDispCodeHash,
      codePreview: "AC-••••-••••-FFFF",
      role: "DISPATCHER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: ADMIN_UID,
      issuedByName: "Studio Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: 0,
      note: "Lockout test",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    wrongUserDb.doc("activation_attempts/wrong_uid").set({
      userId: "wrong_uid",
      failedAttempts: 5,
      lockoutTier: 1,
      lockedUntilMillis: Date.now() + 60_000,
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  // Attacker cannot self-reset lockout to 0
  await assertFails(
    wrongUserDb.doc("activation_attempts/wrong_uid").update({
      failedAttempts: 0,
      lockoutTier: 0,
      lockedUntilMillis: 0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // While locked out, attacker cannot get role_activation_codes or link_codes
  await assertFails(wrongUserDb.doc(`role_activation_codes/${freshDispCodeHash}`).get());
  await assertFails(wrongUserDb.doc("link_codes/CCART1234").get());

  // 8. Admin can delete ONLY unused (ACTIVE / REVOKED / EXPIRED) codes; USED codes and non-Admin deletes fail
  await assertFails(mgrDb.doc(`role_activation_codes/${freshDispCodeHash}`).delete());
  await assertFails(adminDb.doc(`role_activation_codes/${mgrCodeHash}`).delete());
  await assertFails(adminDb.doc(`role_activation_codes/${adminCodeHash}`).delete());
  await assertSucceeds(adminDb.doc(`role_activation_codes/${revokedCodeHash}`).delete());
  await assertSucceeds(adminDb.doc(`role_activation_codes/${expiredCodeHash}`).delete());
  await assertSucceeds(adminDb.doc(`role_activation_codes/${freshDispCodeHash}`).delete());
});

test("Toy Photo Sync: allows synced Base64 data URI up to 250KB, partial photoUri sync, and multi-Admin reads for Team & Child Artisans", async () => {
  const now = new Date(Date.now() - 5000);
  const mainAdminUid = "main_admin_photo";
  const secondAdminUid = "second_admin_photo";
  const orderMgrUid = "order_mgr_photo";
  const dispatcherUid = "dispatcher_photo";
  const childArtisanUid = "child_artisan_photo";
  const outsiderUid = "outsider_photo";

  const mainAdminDb = testEnv
    .authenticatedContext(mainAdminUid, { email: "kundecorate@gmail.com", email_verified: true })
    .firestore();
  const secondAdminDb = testEnv
    .authenticatedContext(secondAdminUid, { email: "coadmin@example.com", email_verified: true })
    .firestore();
  const orderMgrDb = testEnv
    .authenticatedContext(orderMgrUid, { email: "mgr@example.com", email_verified: true })
    .firestore();
  const dispatcherDb = testEnv
    .authenticatedContext(dispatcherUid, { email: "disp@example.com", email_verified: true })
    .firestore();
  const childDb = testEnv
    .authenticatedContext(childArtisanUid, { email: "artisan@example.com", email_verified: true })
    .firestore();
  const outsiderDb = testEnv
    .authenticatedContext(outsiderUid, { email: "outsider@example.com", email_verified: true })
    .firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${mainAdminUid}`).set({
      userId: mainAdminUid,
      displayName: "Main Admin",
      email: "kundecorate@gmail.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${secondAdminUid}`).set({
      userId: secondAdminUid,
      displayName: "Co-Admin",
      email: "coadmin@example.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${orderMgrUid}`).set({
      userId: orderMgrUid,
      displayName: "Order Manager",
      email: "mgr@example.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${dispatcherUid}`).set({
      userId: dispatcherUid,
      displayName: "Dispatcher",
      email: "disp@example.com",
      role: "DISPATCHER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`app_config/workspace`).set({
      ownerUid: mainAdminUid,
      ownerEmail: "kundecorate@gmail.com",
      updatedAt: now,
    });
    await db.doc(`artisan_sessions/${childArtisanUid}`).set({
      childUid: childArtisanUid,
      motherUid: mainAdminUid,
      artisanId: "art_photo_1",
      artisanName: "Fatima",
      linkCode: "CCPHOTO1",
      childEmail: "artisan@example.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const syncedDataUri = "data:image/jpeg;base64," + "A".repeat(4000);
  const oversizedDataUri = "data:image/jpeg;base64," + "A".repeat(250001);

  // Main Admin creates toy with synced Base64 photo (> 500 chars)
  await assertSucceeds(
    mainAdminDb.doc(`users/${mainAdminUid}/toys/toy_main_photo`).set({
      userId: mainAdminUid,
      toyName: "Synced Bunny",
      toyCode: "SYBUN1",
      price: 550,
      photoUri: syncedDataUri,
      height: 18,
      heightUnit: "cm",
      width: 12,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      recordedByUid: mainAdminUid,
      recordedByName: "Main Admin",
      recordedByRole: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Co-Admin creates toy under own workspace with synced photo
  await assertSucceeds(
    secondAdminDb.doc(`users/${secondAdminUid}/toys/toy_coadmin_photo`).set({
      userId: secondAdminUid,
      toyName: "CoAdmin Giraffe",
      toyCode: "CAGIR1",
      price: 680,
      photoUri: syncedDataUri,
      height: 22,
      heightUnit: "cm",
      width: 10,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      recordedByUid: secondAdminUid,
      recordedByName: "Co-Admin",
      recordedByRole: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized photo (> 250,000 bytes) is rejected
  await assertFails(
    mainAdminDb.doc(`users/${mainAdminUid}/toys/toy_oversized`).set({
      userId: mainAdminUid,
      toyName: "Too Big",
      toyCode: "BIG01",
      price: 300,
      photoUri: oversizedDataUri,
      height: 10,
      heightUnit: "cm",
      width: 8,
      widthUnit: "cm",
      categoryId: "cat_1",
      categoryName: "Dolls",
      materialsUsed: [],
      totalMaterialCost: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial photo-sync update succeeds for Admin/Order Manager and fails for Dispatcher/Child
  await assertSucceeds(
    secondAdminDb.doc(`users/${mainAdminUid}/toys/toy_main_photo`).update({
      photoUri: "data:image/jpeg;base64," + "B".repeat(2500),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    dispatcherDb.doc(`users/${mainAdminUid}/toys/toy_main_photo`).update({
      photoUri: syncedDataUri,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    childDb.doc(`users/${mainAdminUid}/toys/toy_main_photo`).update({
      photoUri: syncedDataUri,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Active Child Artisan & Mother Team Members CAN read ALL toys (including toys created by ANY Admin)
  const childAllToys = await assertSucceeds(childDb.collectionGroup("toys").get());
  if (childAllToys.size !== 2) {
    throw new Error(`Expected Child Artisan to see 2 toys across Admins, got ${childAllToys.size}`);
  }
  const mgrAllToys = await assertSucceeds(orderMgrDb.collectionGroup("toys").get());
  if (mgrAllToys.size !== 2) {
    throw new Error(`Expected Order Manager to see 2 toys across Admins, got ${mgrAllToys.size}`);
  }
  const dispAllToys = await assertSucceeds(dispatcherDb.collectionGroup("toys").get());
  if (dispAllToys.size !== 2) {
    throw new Error(`Expected Dispatcher to see 2 toys across Admins, got ${dispAllToys.size}`);
  }

  // Outsider / unactivated user is STILL strictly denied
  await assertFails(outsiderDb.collectionGroup("toys").get());
  await assertFails(outsiderDb.doc(`users/${mainAdminUid}/toys/toy_main_photo`).get());
});

test("Admin Registry & Unregister Cleanup: bootstrapped admin can delete non-self admins/users/sessions/codes while blocking spoofing", async () => {
  const now = new Date(Date.now() - 5000);
  const founderUid = "founder_admin_uid";
  const targetUid = "target_unreg_uid";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`admins/${targetUid}`).set({ role: "ADMIN" });
    await db.doc(`users/${targetUid}`).set({
      userId: targetUid,
      displayName: "Target User",
      email: "batullokhandwala89@gmail.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`activation_attempts/${targetUid}`).set({
      userId: targetUid,
      failedAttempts: 1,
      lockoutTier: 0,
      lockedUntilMillis: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const founderDb = testEnv
    .authenticatedContext(founderUid, { email: "kundecorate@gmail.com", email_verified: true })
    .firestore();
  const unverifiedFounderDb = testEnv
    .authenticatedContext(founderUid, { email: "kundecorate@gmail.com", email_verified: false })
    .firestore();
  const outsiderDb = testEnv
    .authenticatedContext("outsider_uid", { email: "outsider@gmail.com", email_verified: true })
    .firestore();

  // Client cannot create, update, or list admins registry
  await assertFails(founderDb.collection("admins").get());
  await assertFails(founderDb.doc(`admins/${targetUid}`).set({ role: "ADMIN" }));
  await assertFails(outsiderDb.doc(`admins/${targetUid}`).delete());
  await assertFails(unverifiedFounderDb.doc(`admins/${targetUid}`).delete());
  await assertFails(founderDb.doc(`admins/${founderUid}`).delete());

  // Bootstrapped founder admin can read and delete non-self admin/user/attempt records
  await assertSucceeds(founderDb.doc(`admins/${targetUid}`).get());
  await assertSucceeds(founderDb.doc(`admins/${targetUid}`).delete());
  await assertSucceeds(founderDb.doc(`users/${targetUid}`).delete());
  await assertSucceeds(founderDb.doc(`activation_attempts/${targetUid}`).delete());
});

test("Artisan Birthdays Directory: Admin/Order Manager write PII-free entries; Child Artisans & Team read only; Dispatcher/Child/Outsider cannot write", async () => {
  const now = new Date(Date.now() - 5000);
  const adminUid = "bday_admin_uid";
  const childUid = "bday_child_uid";
  const dispatcherUid = "bday_disp_uid";
  const outsiderUid = "bday_outsider_uid";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc("app_config/workspace").set({ ownerUid: adminUid, updatedAt: now });
    await db.doc(`users/${adminUid}`).set({
      userId: adminUid,
      displayName: "Admin Lead",
      email: "kundecorate@gmail.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${dispatcherUid}`).set({
      userId: dispatcherUid,
      displayName: "Dispatcher User",
      email: "disp@example.com",
      role: "DISPATCHER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`artisan_sessions/${childUid}`).set({
      childUid,
      motherUid: adminUid,
      artisanId: "artisan_self",
      artisanName: "Self Artisan",
      linkCode: "CC123456",
      childEmail: "child@example.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(adminUid, { email: "kundecorate@gmail.com", email_verified: true }).firestore();
  const childDb = testEnv.authenticatedContext(childUid, { email: "child@example.com", email_verified: true }).firestore();
  const dispatcherDb = testEnv.authenticatedContext(dispatcherUid, { email: "disp@example.com", email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(outsiderUid, { email: "outsider@example.com", email_verified: true }).firestore();

  // Admin can publish PII-free birthday & waras entry
  await assertSucceeds(
    adminDb.doc(`users/${adminUid}/artisan_birthdays/artisan_other`).set({
      userId: adminUid,
      artisanId: "artisan_other",
      artisanName: "Batul Bharmal",
      dobMillis: 723254400000,
      warasMillis: 723254400000,
      active: true,
      updatedAt: now,
    })
  );

  // Reject any attempt to store PII fields (mobileNo/panNo) in artisan_birthdays
  await assertFails(
    adminDb.doc(`users/${adminUid}/artisan_birthdays/artisan_pii`).set({
      userId: adminUid,
      artisanId: "artisan_pii",
      artisanName: "Batul Bharmal",
      dobMillis: 723254400000,
      mobileNo: "9876543210",
      active: true,
      updatedAt: now,
    })
  );

  // Active Child Artisan & Dispatcher CAN list/read artisan_birthdays (including collectionGroup)
  const childSnap = await assertSucceeds(childDb.collectionGroup("artisan_birthdays").get());
  if (childSnap.size !== 1) {
    throw new Error(`Expected active Child Artisan to read 1 birthday entry, got ${childSnap.size}`);
  }
  await assertSucceeds(dispatcherDb.collection(`users/${adminUid}/artisan_birthdays`).get());

  // Child Artisan, Dispatcher, and Outsider CANNOT create/update/delete artisan_birthdays
  await assertFails(
    childDb.doc(`users/${adminUid}/artisan_birthdays/artisan_other`).update({
      artisanName: "Tampered",
      updatedAt: now,
    })
  );
  await assertFails(
    dispatcherDb.doc(`users/${adminUid}/artisan_birthdays/artisan_disp_add`).set({
      userId: adminUid,
      artisanId: "artisan_disp_add",
      artisanName: "Unauthorized",
      active: true,
      updatedAt: now,
    })
  );
  await assertFails(outsiderDb.collectionGroup("artisan_birthdays").get());
  await assertFails(outsiderDb.doc(`users/${adminUid}/artisan_birthdays/artisan_other`).get());
});

test("Activation Code edge cases: 3-write batch with attempt reset, expired lockout, revoked child re-link, and saturated attempts", async () => {
  const past = new Date(Date.now() - 10_000);
  const adminUid = "admin_act_edge";
  const roleUserUid = "role_retry_uid";
  const revokedChildUid = "revoked_child_uid";
  const revokedToRoleUid = "revoked_to_role_uid";
  const saturatedUid = "saturated_uid";

  const roleCodeHash = sha256Hex("ACRETRY7777HHHH");
  const roleAfterRevokeHash = sha256Hex("ACREV2MGR8888JJ");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${adminUid}`).set({
      userId: adminUid,
      displayName: "Admin",
      email: "kundecorate@gmail.com",
      role: "ADMIN",
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`role_activation_codes/${roleCodeHash}`).set({
      codeHash: roleCodeHash,
      codePreview: "AC-••••-••••-HHHH",
      role: "ORDER_MANAGER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: adminUid,
      issuedByName: "Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: 0,
      note: "Retry test",
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`role_activation_codes/${roleAfterRevokeHash}`).set({
      codeHash: roleAfterRevokeHash,
      codePreview: "AC-••••-••••-88JJ",
      role: "DISPATCHER",
      status: "ACTIVE",
      assignedEmail: "",
      issuedByUid: adminUid,
      issuedByName: "Admin",
      usedByUid: "",
      usedByEmail: "",
      usedAtMillis: 0,
      expiresAtMillis: 0,
      note: "Revoked child to dispatcher",
      createdAt: past,
      updatedAt: past,
    });
    // User had prior failed attempts and an expired Tier 1 lockout
    await db.doc(`activation_attempts/${roleUserUid}`).set({
      userId: roleUserUid,
      failedAttempts: 5,
      lockoutTier: 1,
      lockedUntilMillis: Date.now() - 5000,
      createdAt: past,
      updatedAt: past,
    });
    // Revoked child device (active: false) + prior failed attempt
    await db.doc(`artisan_sessions/${revokedChildUid}`).set({
      childUid: revokedChildUid,
      motherUid: adminUid,
      artisanId: "artisan_r1",
      artisanName: "Fatema",
      linkCode: "CCOLD1111",
      childEmail: "fatema@gmail.com",
      active: false,
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`activation_attempts/${revokedChildUid}`).set({
      userId: revokedChildUid,
      failedAttempts: 2,
      lockoutTier: 0,
      lockedUntilMillis: 0,
      createdAt: past,
      updatedAt: past,
    });
    await db.doc("link_codes/CCNEW2222").set({
      code: "CCNEW2222",
      motherUid: adminUid,
      artisanId: "artisan_r1",
      artisanName: "Fatema",
      claimedByUid: "",
      active: true,
      createdAt: past,
      updatedAt: past,
    });
    // Revoked child device migrating to Dispatcher role
    await db.doc(`artisan_sessions/${revokedToRoleUid}`).set({
      childUid: revokedToRoleUid,
      motherUid: adminUid,
      artisanId: "artisan_r2",
      artisanName: "Mariya",
      linkCode: "CCOLD3333",
      childEmail: "mariya@gmail.com",
      active: false,
      createdAt: past,
      updatedAt: past,
    });
    // Saturated attempts at 100
    await db.doc(`activation_attempts/${saturatedUid}`).set({
      userId: saturatedUid,
      failedAttempts: 100,
      lockoutTier: 3,
      lockedUntilMillis: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    });
  });

  const roleUserDb = testEnv.authenticatedContext(roleUserUid, { email: "mgr.retry@gmail.com", email_verified: true }).firestore();
  const revokedChildDb = testEnv.authenticatedContext(revokedChildUid, { email: "fatema@gmail.com", email_verified: true }).firestore();
  const revokedToRoleDb = testEnv.authenticatedContext(revokedToRoleUid, { email: "mariya@gmail.com", email_verified: true }).firestore();
  const saturatedDb = testEnv.authenticatedContext(saturatedUid, { email: "sat@gmail.com", email_verified: true }).firestore();

  // 1. 3-write batch role activation resets existing activation_attempts after expired lockout
  const roleRetryBatch = roleUserDb.batch();
  roleRetryBatch.update(roleUserDb.doc(`role_activation_codes/${roleCodeHash}`), {
    status: "USED",
    usedByUid: roleUserUid,
    usedByEmail: "mgr.retry@gmail.com",
    usedAtMillis: Date.now() - 200,
    updatedAt: new Date(Date.now() - 200),
  });
  roleRetryBatch.set(roleUserDb.doc(`users/${roleUserUid}`), {
    userId: roleUserUid,
    displayName: "Retry Manager",
    email: "mgr.retry@gmail.com",
    role: "ORDER_MANAGER",
    activationCodeHash: roleCodeHash,
    createdAt: new Date(Date.now() - 200),
    updatedAt: new Date(Date.now() - 200),
  });
  roleRetryBatch.update(roleUserDb.doc(`activation_attempts/${roleUserUid}`), {
    failedAttempts: 0,
    lockoutTier: 0,
    lockedUntilMillis: 0,
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(roleRetryBatch.commit());

  // 2. Revoked child device re-links with new CC code & resets activation_attempts in 3-write batch
  const relinkBatch = revokedChildDb.batch();
  relinkBatch.update(revokedChildDb.doc("link_codes/CCNEW2222"), {
    claimedByUid: revokedChildUid,
    updatedAt: new Date(Date.now() - 200),
  });
  relinkBatch.set(revokedChildDb.doc(`artisan_sessions/${revokedChildUid}`), {
    childUid: revokedChildUid,
    motherUid: adminUid,
    artisanId: "artisan_r1",
    artisanName: "Fatema",
    linkCode: "CCNEW2222",
    childEmail: "fatema@gmail.com",
    active: true,
    createdAt: new Date(Date.now() - 200),
    updatedAt: new Date(Date.now() - 200),
  });
  relinkBatch.update(revokedChildDb.doc(`activation_attempts/${revokedChildUid}`), {
    failedAttempts: 0,
    lockoutTier: 0,
    lockedUntilMillis: 0,
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(relinkBatch.commit());

  // 3. Revoked child device can onboard as Mother role with valid AC code
  const migrateBatch = revokedToRoleDb.batch();
  migrateBatch.update(revokedToRoleDb.doc(`role_activation_codes/${roleAfterRevokeHash}`), {
    status: "USED",
    usedByUid: revokedToRoleUid,
    usedByEmail: "mariya@gmail.com",
    usedAtMillis: Date.now() - 200,
    updatedAt: new Date(Date.now() - 200),
  });
  migrateBatch.set(revokedToRoleDb.doc(`users/${revokedToRoleUid}`), {
    userId: revokedToRoleUid,
    displayName: "Mariya Dispatcher",
    email: "mariya@gmail.com",
    role: "DISPATCHER",
    activationCodeHash: roleAfterRevokeHash,
    createdAt: new Date(Date.now() - 200),
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(migrateBatch.commit());

  // 4. Saturated failedAttempts == 100 can still record another tier escalation
  await assertSucceeds(
    saturatedDb.doc(`activation_attempts/${saturatedUid}`).update({
      failedAttempts: 100,
      lockoutTier: 4,
      lockedUntilMillis: Date.now() + 900_000,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("HT Office Payments: enforces duplicate-safe immutable saves and linked child artisan reads", async () => {
  const adminUid = "admin_ht_1";
  const managerUid = "mgr_ht_1";
  const dispatcherUid = "disp_ht_1";
  const childUid = "child_ht_1";
  const otherChildUid = "child_ht_2";
  const now = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc("app_config/workspace").set({
      ownerUid: adminUid,
      updatedAt: now,
    });
    await db.doc(`users/${adminUid}`).set({
      userId: adminUid,
      displayName: "Admin Lead",
      email: "admin.ht@gmail.com",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${managerUid}`).set({
      userId: managerUid,
      displayName: "Order Manager",
      email: "mgr.ht@gmail.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${dispatcherUid}`).set({
      userId: dispatcherUid,
      displayName: "Dispatcher",
      email: "disp.ht@gmail.com",
      role: "DISPATCHER",
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`artisan_sessions/${childUid}`).set({
      childUid,
      motherUid: adminUid,
      artisanId: "art_bharmal",
      artisanName: "Bharmal Alifiyaben",
      linkCode: "CCHT1111",
      childEmail: "alifiya@gmail.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`artisan_sessions/${otherChildUid}`).set({
      childUid: otherChildUid,
      motherUid: adminUid,
      artisanId: "art_other",
      artisanName: "Other Artisan",
      linkCode: "CCHT2222",
      childEmail: "other@gmail.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(adminUid, { email: "admin.ht@gmail.com", email_verified: true }).firestore();
  const managerDb = testEnv.authenticatedContext(managerUid, { email: "mgr.ht@gmail.com", email_verified: true }).firestore();
  const dispatcherDb = testEnv.authenticatedContext(dispatcherUid, { email: "disp.ht@gmail.com", email_verified: true }).firestore();
  const childDb = testEnv.authenticatedContext(childUid, { email: "alifiya@gmail.com", email_verified: true }).firestore();
  const otherChildDb = testEnv.authenticatedContext(otherChildUid, { email: "other@gmail.com", email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();

  const paymentDocId = "htpay_20875_43247177376";
  await assertSucceeds(
    managerDb.doc(`users/${adminUid}/ht_office_payments/${paymentDocId}`).set({
      userId: adminUid,
      mouze: "RAJKOT (QUTBI MOHALLA)",
      refId: "20875",
      artisanName: "BHARMAL ALIFIYABEN MAHMADBHAI",
      accountNo: "43247177376",
      accountNoNormalized: "43247177376",
      artisanId: "",
      paymentDateText: "05/11/2026",
      paymentDateMillis: 1793836800000,
      amount: 1165,
      recordedByUid: managerUid,
      recordedByName: "Order Manager",
      recordedByRole: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Dispatcher cannot create payment records
  await assertFails(
    dispatcherDb.doc(`users/${adminUid}/ht_office_payments/htpay_99999_43247177376`).set({
      userId: adminUid,
      mouze: "RAJKOT",
      refId: "99999",
      artisanName: "Test",
      accountNo: "43247177376",
      accountNoNormalized: "43247177376",
      artisanId: "art_bharmal",
      paymentDateText: "05/11/2026",
      paymentDateMillis: 1793836800000,
      amount: 500,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Full overwrite / modifying immutable refId or amount fails (duplicate overwrite protection)
  await assertFails(
    adminDb.doc(`users/${adminUid}/ht_office_payments/${paymentDocId}`).update({
      amount: 9999,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin / Manager CAN link unmatched payment to an artisanId when artisan bank A/C is saved
  await assertSucceeds(
    adminDb.doc(`users/${adminUid}/ht_office_payments/${paymentDocId}`).update({
      artisanId: "art_bharmal",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Linked child artisan can query & read only their own artisanId records
  await assertSucceeds(
    childDb.collection(`users/${adminUid}/ht_office_payments`)
      .where("artisanId", "==", "art_bharmal")
      .get()
  );
  // Another child artisan or outsider cannot read it
  await assertFails(
    otherChildDb.doc(`users/${adminUid}/ht_office_payments/${paymentDocId}`).get()
  );
  await assertFails(
    outsiderDb.doc(`users/${adminUid}/ht_office_payments/${paymentDocId}`).get()
  );
});

