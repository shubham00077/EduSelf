const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_shubham";
const ADMIN_EMAIL = "shubhamjan297@gmail.com";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
}

function futureDate(ms = 120000) {
  return new Date(Date.now() + ms);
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("books").where("published", "==", true).get());
  await assertFails(unauth.collection("categories").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("platform_settings").doc("global").get());
});

test("Bootstrapped Super Admin and Student user creation, isolation & anti-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@uni.edu", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@uni.edu", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const created = pastDate(5000);

  // Student cannot self-create as ADMIN or SUPER_ADMIN
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Alice",
      email: "alice@uni.edu",
      role: "SUPER_ADMIN",
      mobileNumber: "",
      college: "IIT",
      courseDegree: "B.Tech",
      suspended: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student creates own STUDENT profile cleanly
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      fullName: "Alice Verma",
      email: "alice@uni.edu",
      role: "STUDENT",
      mobileNumber: "",
      college: "IIT Delhi",
      courseDegree: "B.Tech CS",
      suspended: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student cannot mutate role or suspended flag on own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Owner partial profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      college: "IIT Bombay",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read/list fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Tampered future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      fullName: "Bob",
      email: "bob@uni.edu",
      role: "STUDENT",
      mobileNumber: "",
      college: "",
      courseDegree: "",
      suspended: false,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  // Bootstrapped Super Admin creates SUPER_ADMIN doc and lists users
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      fullName: "Shubham Jan",
      email: ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      mobileNumber: "",
      college: "StudyShelf",
      courseDegree: "Admin",
      suspended: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: pastDate(200),
    })
  );
});

test("Catalog books, categories, settings & reviews obey Admin write and Student published filter", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@uni.edu", email_verified: true }).firestore();
  const created = pastDate(5000);

  const bookPayload = {
    title: "Data Structures & Algorithms",
    author: "Dr. Aarav Mehta",
    description: "Algorithms textbook",
    categoryId: "cat_cs",
    categoryName: "Computer Science",
    subcategoryName: "Algorithms",
    publisher: "Oxford",
    publicationYear: 2025,
    language: "English",
    totalPages: 8,
    fileSizeLabel: "1.8 MB",
    isbn: "978-93-5480-101-2",
    keywords: "dsa, graphs",
    coverKey: "cover_cs",
    pdfSourceType: "ASSET",
    pdfPathOrUri: "books/ds_algorithms.pdf",
    downloadPriceInr: 49,
    freeDownload: false,
    onlineReadingEnabled: true,
    published: true,
    featured: true,
    trending: true,
    ratingAvg: 4.9,
    ratingCount: 10,
    readCount: 100,
    downloadCount: 25,
    copyrightConfirmed: true,
    createdAt: created,
    updatedAt: created,
  };

  // Student cannot write book
  await assertFails(aliceDb.collection("books").doc("book_dsa").set(bookPayload));

  // Admin writes published & draft book
  await assertSucceeds(adminDb.collection("books").doc("book_dsa").set(bookPayload));
  await assertSucceeds(
    adminDb.collection("books").doc("book_draft").set({
      ...bookPayload,
      title: "Draft Book",
      published: false,
    })
  );

  // Student filtered query succeeds; unfiltered query fails (draft leak prevention)
  await assertSucceeds(aliceDb.collection("books").where("published", "==", true).get());
  await assertFails(aliceDb.collection("books").get());
  await assertFails(aliceDb.collection("books").doc("book_draft").get());

  // Admin unfiltered query succeeds
  await assertSucceeds(adminDb.collection("books").get());

  // Student review per userId succeeds, cannot impersonate Bob
  await assertSucceeds(
    aliceDb.collection("books").doc("book_dsa").collection("reviews").doc(ALICE_UID).set({
      bookId: "book_dsa",
      userId: ALICE_UID,
      userName: "Alice Verma",
      rating: 5,
      comment: "Great textbook with clear proofs.",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("books").doc("book_dsa").collection("reviews").doc(BOB_UID).set({
      bookId: "book_dsa",
      userId: BOB_UID,
      userName: "Bob",
      rating: 1,
      comment: "Impersonated review",
      createdAt: pastDate(1000),
    })
  );
});

test("User reading progress, bookmarks, credits & downloads are owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@uni.edu", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@uni.edu", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reading_progress").doc("book_dsa").set({
      bookId: "book_dsa",
      currentPage: 2,
      totalPages: 8,
      continuousScroll: true,
      nightMode: false,
      lastReadAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1").set({
      bookId: "book_dsa",
      bookTitle: "Data Structures & Algorithms",
      pageNumber: 2,
      note: "AVL tree balance",
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reading_credits").doc("current").set({
      freeSecondsRemaining: 300,
      bonusSecondsRemaining: 600,
      dailyRewardsClaimed: 1,
      lastResetDate: "2026-12-06",
      lastRewardAtMillis: Date.now() - 20000,
      expiresAtMillis: Date.now() + 3600000,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reading_credits").doc("current").get());
});

test("Purchases, payments, reward_events replay protection, notifications & support tickets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@uni.edu", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@uni.edu", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // Purchase docId must match {uid}_{bookId}
  await assertSucceeds(
    aliceDb.collection("purchases").doc(`${ALICE_UID}_book_dsa`).set({
      userId: ALICE_UID,
      bookId: "book_dsa",
      bookTitle: "Data Structures & Algorithms",
      amountInr: 49,
      paymentId: "pay_101",
      purchasedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("purchases").doc("arbitrary_id").set({
      userId: ALICE_UID,
      bookId: "book_dsa",
      bookTitle: "Data Structures & Algorithms",
      amountInr: 49,
      paymentId: "pay_101",
      purchasedAt: pastDate(1000),
    })
  );

  // Reward event replay protection via create-only docId {uid}_{txId}
  const txId = "ADMOB-TEST-TX-ABC123";
  await assertSucceeds(
    aliceDb.collection("reward_events").doc(`${ALICE_UID}_${txId}`).set({
      userId: ALICE_UID,
      userName: "Alice Verma",
      rewardTransactionId: txId,
      adUnitId: "ca-app-pub-3940256099942544/5224354917",
      grantedSeconds: 600,
      verified: true,
      createdAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("reward_events").doc(`${ALICE_UID}_${txId}`).set({
      userId: ALICE_UID,
      userName: "Alice Verma",
      rewardTransactionId: txId,
      adUnitId: "ca-app-pub-3940256099942544/5224354917",
      grantedSeconds: 600,
      verified: true,
      createdAt: pastDate(500),
    })
  );

  // Scoped queries match security rules
  await assertSucceeds(aliceDb.collection("purchases").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("purchases").get());

  // Notifications broadcast + scoped user query
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_welcome").set({
      targetUserId: "__ALL__",
      title: "Welcome to StudyShelf",
      message: "New books published!",
      categoryTag: "Announcement",
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("notifications").where("targetUserId", "in", [ALICE_UID, "__ALL__"]).get()
  );
  await assertFails(aliceDb.collection("notifications").get());

  // Support ticket flow
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userName: "Alice Verma",
      userEmail: "alice@uni.edu",
      type: "Support",
      subject: "Download receipt check",
      description: "Need invoice copy for college reimbursement.",
      status: "OPEN",
      adminReply: "",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(bobDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Sent to your email.",
      updatedAt: pastDate(500),
    })
  );
});

test("Home image slider banners allow Admin CRUD and Student read-only", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@uni.edu", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const slidePayload = {
    imagePresetKey: "hero_library",
    linkedBookId: "book_dsa",
    displayOrder: 1,
    active: true,
    createdAt: pastDate(2000),
  };

  await assertFails(unauth.collection("home_banners").get());
  await assertFails(aliceDb.collection("home_banners").doc("slide_1").set(slidePayload));

  await assertSucceeds(adminDb.collection("home_banners").doc("slide_1").set(slidePayload));
  await assertSucceeds(aliceDb.collection("home_banners").where("active", "==", true).get());
  await assertSucceeds(
    adminDb.collection("home_banners").doc("slide_1").update({
      active: false,
    })
  );
  await assertFails(aliceDb.collection("home_banners").doc("slide_1").delete());
  await assertSucceeds(adminDb.collection("home_banners").doc("slide_1").delete());
});
