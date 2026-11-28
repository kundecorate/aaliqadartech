const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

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

  // Regular user creating ORDER_MANAGER succeeds; updating own role fails
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "ORDER_MANAGER",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      role: "ADMIN",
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

  // Invalid PAN fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/artisans`).doc("art_bad_pan").set({
      userId: ALICE_UID,
      artisanName: "Test",
      mobileNo: "9876543210",
      itsNo: "ITS1",
      panNo: "INVALIDPAN",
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



