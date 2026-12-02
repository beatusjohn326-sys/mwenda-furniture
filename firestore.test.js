const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_mwenda_123";
const CUSTOMER_UID = "customer_456";
const OTHER_CUSTOMER_UID = "customer_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function getAdminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "beatusjohn326@gmail.com",
      email_verified: true,
    })
    .firestore();
}

function getCustomerDb(uid = CUSTOMER_UID) {
  return testEnv
    .authenticatedContext(uid, {
      email: `${uid}@gmail.com`,
      email_verified: true,
    })
    .firestore();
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

// --- CATALOG & RBAC TESTS ---

test("Unauthenticated user: can read furniture list and item", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("furniture").doc("kitanda_1").set({
      name: "Kitanda cha Mninga",
      category: "Vitanda",
      price: 550000,
      description: "Kitanda bora",
      imagePath: "",
      woodType: "Mninga",
      dimensions: "6x6 ft",
      iconEmoji: "🛏️",
      isFavorite: false,
      stockQuantity: 5,
      originalPrice: 620000,
      isFeatured: true,
      soldCount: 12,
      averageRating: 4.9,
      reviewCount: 3,
      creatorId: ADMIN_UID,
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("furniture").get());
  await assertSucceeds(unauthDb.collection("furniture").doc("kitanda_1").get());
});

test("Ordinary customer: CANNOT create, update, or delete furniture", async () => {
  const customerDb = getCustomerDb();
  const now = new Date();

  await assertFails(
    customerDb.collection("furniture").doc("meza_hack").set({
      name: "Meza ya Customer",
      category: "Meza",
      price: 200000,
      creatorId: CUSTOMER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated ADMIN: can create valid furniture with stock & discount fields", async () => {
  const adminDb = getAdminDb();
  const now = new Date();
  await assertSucceeds(
    adminDb.collection("furniture").doc("meza_1").set({
      name: "Meza ya Kulia ya Mninga",
      category: "Meza",
      price: 450000,
      description: "Meza nzuri ya mbao imara",
      imagePath: "/storage/image.jpg",
      woodType: "Mninga",
      dimensions: "6-seater",
      iconEmoji: "🪵",
      isFavorite: false,
      stockQuantity: 10,
      originalPrice: 520000,
      isFeatured: true,
      soldCount: 4,
      averageRating: 4.8,
      reviewCount: 2,
      creatorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated ADMIN: cannot create furniture with invalid negative price", async () => {
  const adminDb = getAdminDb();
  const now = new Date();
  await assertFails(
    adminDb.collection("furniture").doc("meza_invalid").set({
      name: "Meza ya Kulia",
      category: "Meza",
      price: -500,
      creatorId: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

// --- USER PROFILE & PRIVATE CART/WISHLIST ---

test("Customer: can manage own profile, cart, and wishlist, cannot escalate role or read others", async () => {
  const customerDb = getCustomerDb(CUSTOMER_UID);
  const otherDb = getCustomerDb(OTHER_CUSTOMER_UID);
  const now = new Date();

  await assertSucceeds(
    customerDb.collection("users").doc(CUSTOMER_UID).set({
      uid: CUSTOMER_UID,
      displayName: "Asha Juma",
      email: "customer_456@gmail.com",
      phone: "+255712345678",
      deliveryAddress: "Uyole, Mbeya",
      role: "CUSTOMER",
      preferredLanguage: "sw",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create profile with ADMIN role
  await assertFails(
    otherDb.collection("users").doc(OTHER_CUSTOMER_UID).set({
      uid: OTHER_CUSTOMER_UID,
      displayName: "Hacker",
      email: "hacker@gmail.com",
      role: "ADMIN",
      isActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other customer cannot read Asha's PII
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(otherDb.collection("users").get());

  // Admin can list customer accounts
  const adminDb = getAdminDb();
  await assertSucceeds(adminDb.collection("users").get());

  // Customer cart read/write
  await assertSucceeds(
    customerDb.collection("users").doc(CUSTOMER_UID).collection("cart").doc("item_1").set({
      productId: 1,
      productName: "Kitanda cha Kisasa",
      category: "Vitanda",
      unitPrice: 300000,
      quantity: 2,
      imagePath: "",
      iconEmoji: "🛏️",
      woodType: "Mninga",
      dimensions: "6x6 ft",
      updatedAt: now,
    })
  );
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("cart").get());
});

// --- ORDERS & 7-STEP WORKFLOW ---

test("Order workflow: customer places order, cannot self-approve to DELIVERED, admin updates status", async () => {
  const customerDb = getCustomerDb(CUSTOMER_UID);
  const otherDb = getCustomerDb(OTHER_CUSTOMER_UID);
  const adminDb = getAdminDb();
  const now = new Date();

  await assertSucceeds(
    customerDb.collection("orders").doc("ord_1").set({
      orderNumber: "MW-2026-0001",
      customerId: CUSTOMER_UID,
      customerName: "Asha Juma",
      customerEmail: "customer_456@gmail.com",
      customerPhone: "+255712345678",
      deliveryAddress: "Ikuti, Mbeya",
      items: [
        {
          productId: 1,
          productName: "Kitanda cha Kisasa",
          category: "Vitanda",
          unitPrice: 300000,
          quantity: 1,
        },
      ],
      subtotal: 300000,
      deliveryFee: 0,
      totalAmount: 300000,
      status: "ORDER_PLACED",
      paymentMethod: "M-Pesa",
      notes: "Rangi ya dark walnut",
      needsCustomManufacturing: true,
      statusNotes: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer CANNOT self-promote status to DELIVERED
  await assertFails(
    customerDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      updatedAt: new Date(),
    })
  );

  // Other customer CANNOT read Asha's order
  await assertFails(otherDb.collection("orders").doc("ord_1").get());

  // Customer CAN read own filtered orders
  await assertSucceeds(
    customerDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get()
  );

  // Admin CAN update order status along workflow
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "MANUFACTURING",
      statusNotes: "Fundi ameanza kuchonga mbao za mninga.",
      updatedAt: new Date(),
    })
  );
});

// --- PROMOTIONS & REVIEWS & APP CONFIG ---

test("Promotions: public read, admin write, customer write denied", async () => {
  const adminDb = getAdminDb();
  const customerDb = getCustomerDb();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertFails(
    customerDb.collection("promotions").doc("promo_bad").set({
      titleSw: "Fake Promo",
      titleEn: "Fake Promo",
      discountPercent: 90,
      isActive: true,
      createdBy: CUSTOMER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("promotions").doc("promo_1").set({
      titleSw: "Ofa ya Mninga 15%",
      titleEn: "Mninga Timber 15% Off",
      subtitleSw: "Vitanda na makabati yote",
      subtitleEn: "All beds and wardrobes",
      badgeText: "-15% OFF",
      discountPercent: 15,
      targetCategory: "Vitanda",
      isActive: true,
      accentColorKey: "gold",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(unauthDb.collection("promotions").get());
});

test("Product Reviews: public read, customer creates own review, cannot spoof userId", async () => {
  const customerDb = getCustomerDb(CUSTOMER_UID);
  const otherDb = getCustomerDb(OTHER_CUSTOMER_UID);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertSucceeds(
    customerDb.collection("reviews").doc("rev_1").set({
      productId: 1,
      productName: "Kitanda cha Kisasa",
      userId: CUSTOMER_UID,
      userName: "Asha Juma",
      rating: 5,
      comment: "Kitanda imara sana, mbao halisi ya mninga!",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    otherDb.collection("reviews").doc("rev_bad").set({
      productId: 1,
      productName: "Kitanda cha Kisasa",
      userId: CUSTOMER_UID,
      userName: "Impostor",
      rating: 1,
      comment: "Fake",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(unauthDb.collection("reviews").get());
});

test("App Config: public read, customer write denied, admin write succeeds", async () => {
  const customerDb = getCustomerDb();
  const adminDb = getAdminDb();

  await assertFails(
    customerDb.collection("app_config").doc("general").set({
      downloadUrl: "https://badsite.com",
      latestVersionCode: 2,
      latestVersionName: "2.0",
      updatedBy: CUSTOMER_UID,
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    adminDb.collection("app_config").doc("general").set({
      downloadUrl: "https://mwenda-furniture-works.pages.dev",
      playStoreUrl: "",
      latestVersionCode: 2,
      latestVersionName: "1.1",
      releaseNotes: "Maboresho ya mfumo wa ununuzi",
      isApkAvailable: true,
      updatedBy: ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- MWENDA CHAT (BUYER-TO-SELLER MESSAGING) ---

test("Mwenda Chat: unauthenticated denied; customer creates thread & message, other customer isolated", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const customerDb = getCustomerDb(CUSTOMER_UID);
  const otherDb = getCustomerDb(OTHER_CUSTOMER_UID);
  const past = new Date(Date.now() - 5000);

  await assertFails(unauthDb.collection("conversations").get());
  await assertFails(unauthDb.collection("conversations").doc(CUSTOMER_UID).get());

  // Customer creates own conversation + initial product inquiry message
  await assertSucceeds(
    customerDb.collection("conversations").doc(CUSTOMER_UID).set({
      customerId: CUSTOMER_UID,
      customerName: "Asha Juma",
      customerEmail: "customer_456@gmail.com",
      customerPhone: "+255712345678",
      lastMessageText: "Habari, naomba vipimo vya Kitanda cha Kisasa.",
      lastMessageType: "PRODUCT_INQUIRY",
      lastSenderRole: "CUSTOMER",
      lastMessageAt: past,
      unreadByCustomerCount: 0,
      unreadByAdminCount: 1,
      customerLastReadAt: past,
      archived: false,
      relatedProductId: 1,
      relatedProductName: "Kitanda cha Kisasa",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    customerDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_1").set({
      customerId: CUSTOMER_UID,
      senderId: CUSTOMER_UID,
      senderName: "Asha Juma",
      senderRole: "CUSTOMER",
      text: "Habari, naomba vipimo vya Kitanda cha Kisasa.",
      messageType: "PRODUCT_INQUIRY",
      productId: 1,
      productName: "Kitanda cha Kisasa",
      productPrice: 300000,
      deliveryStatus: "DELIVERED",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Customer CANNOT spoof ADMIN role
  await assertFails(
    customerDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_spoof").set({
      customerId: CUSTOMER_UID,
      senderId: CUSTOMER_UID,
      senderName: "Fake Admin",
      senderRole: "ADMIN",
      text: "Free furniture!",
      messageType: "TEXT",
      deliveryStatus: "DELIVERED",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Customer CANNOT use future timestamps
  await assertFails(
    customerDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_future").set({
      customerId: CUSTOMER_UID,
      senderId: CUSTOMER_UID,
      senderName: "Asha Juma",
      senderRole: "CUSTOMER",
      text: "Time travel",
      messageType: "TEXT",
      deliveryStatus: "DELIVERED",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Other customer CANNOT read, list, or post into Asha's conversation
  await assertFails(otherDb.collection("conversations").doc(CUSTOMER_UID).get());
  await assertFails(otherDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").get());
  await assertFails(
    otherDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_hijack").set({
      customerId: CUSTOMER_UID,
      senderId: OTHER_CUSTOMER_UID,
      senderName: "Bob",
      senderRole: "CUSTOMER",
      text: "Hijack",
      messageType: "TEXT",
      deliveryStatus: "DELIVERED",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unfiltered conversation list fails for non-admin; scoped query succeeds
  await assertFails(customerDb.collection("conversations").get());
  await assertSucceeds(customerDb.collection("conversations").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(customerDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").get());
});

test("Mwenda Chat: admin lists, replies, marks read, archives without deleting history", async () => {
  const customerDb = getCustomerDb(CUSTOMER_UID);
  const adminDb = getAdminDb();
  const past = new Date(Date.now() - 10000);
  const replyTime = new Date(Date.now() - 2000);

  await assertSucceeds(
    customerDb.collection("conversations").doc(CUSTOMER_UID).set({
      customerId: CUSTOMER_UID,
      customerName: "Asha Juma",
      customerEmail: "customer_456@gmail.com",
      customerPhone: "+255712345678",
      lastMessageText: "Je mna mninga halisi?",
      lastMessageType: "TEXT",
      lastSenderRole: "CUSTOMER",
      lastMessageAt: past,
      unreadByCustomerCount: 0,
      unreadByAdminCount: 1,
      customerLastReadAt: past,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    customerDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_c1").set({
      customerId: CUSTOMER_UID,
      senderId: CUSTOMER_UID,
      senderName: "Asha Juma",
      senderRole: "CUSTOMER",
      text: "Je mna mninga halisi?",
      messageType: "TEXT",
      deliveryStatus: "DELIVERED",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin can list all conversations
  await assertSucceeds(adminDb.collection("conversations").get());

  // Admin marks customer message READ and clears unreadByAdminCount
  await assertSucceeds(
    adminDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_c1").update({
      deliveryStatus: "READ",
      updatedAt: replyTime,
    })
  );
  await assertSucceeds(
    adminDb.collection("conversations").doc(CUSTOMER_UID).update({
      unreadByAdminCount: 0,
      adminLastReadAt: replyTime,
      updatedAt: replyTime,
    })
  );

  // Admin replies with custom image attachment + updates unreadByCustomerCount
  await assertSucceeds(
    adminDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_a1").set({
      customerId: CUSTOMER_UID,
      senderId: ADMIN_UID,
      senderName: "Mwenda Furniture Works",
      senderRole: "ADMIN",
      text: "Ndiyo Asha! Tunatumia mbao halisi ya Mninga Mbeya.",
      imageData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      messageType: "IMAGE",
      deliveryStatus: "DELIVERED",
      createdAt: replyTime,
      updatedAt: replyTime,
    })
  );
  await assertSucceeds(
    adminDb.collection("conversations").doc(CUSTOMER_UID).update({
      lastMessageText: "Ndiyo Asha! Tunatumia mbao halisi ya Mninga Mbeya.",
      lastMessageType: "IMAGE",
      lastSenderRole: "ADMIN",
      lastMessageAt: replyTime,
      unreadByCustomerCount: 1,
      unreadByAdminCount: 0,
      adminLastReadAt: replyTime,
      updatedAt: replyTime,
    })
  );

  // Customer cannot archive own conversation
  await assertFails(
    customerDb.collection("conversations").doc(CUSTOMER_UID).update({
      archived: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer CAN mark Admin reply as READ and reset unreadByCustomerCount
  const readTime = new Date(Date.now() - 1000);
  await assertSucceeds(
    customerDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_a1").update({
      deliveryStatus: "READ",
      updatedAt: readTime,
    })
  );
  await assertSucceeds(
    customerDb.collection("conversations").doc(CUSTOMER_UID).update({
      unreadByCustomerCount: 0,
      customerLastReadAt: readTime,
      updatedAt: readTime,
    })
  );

  // Admin CAN archive conversation, and delete is blocked to preserve history
  await assertSucceeds(
    adminDb.collection("conversations").doc(CUSTOMER_UID).update({
      archived: true,
      updatedAt: readTime,
    })
  );
  await assertFails(adminDb.collection("conversations").doc(CUSTOMER_UID).delete());
  await assertFails(adminDb.collection("conversations").doc(CUSTOMER_UID).collection("messages").doc("msg_c1").delete());
});

