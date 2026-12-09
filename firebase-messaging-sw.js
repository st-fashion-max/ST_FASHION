// Firebase Cloud Messaging service worker untuk ST.FASHION PWA
importScripts("https://www.gstatic.com/firebasejs/10.12.2/firebase-app-compat.js");
importScripts("https://www.gstatic.com/firebasejs/10.12.2/firebase-messaging-compat.js");

firebase.initializeApp({
  apiKey: "AIzaSyBFHKL4j_SlTQYYu3nemK-7oZOEJ25ik_M",
  authDomain: "st-fashion-cc9f1.firebaseapp.com",
  projectId: "st-fashion-cc9f1",
  storageBucket: "st-fashion-cc9f1.firebasestorage.app",
  messagingSenderId: "896806428139",
  appId: "1:896806428139:web:513e5676ac96cc3b7acdae"
});

const messaging = firebase.messaging();

messaging.onBackgroundMessage((payload) => {
  // Firebase otomatis menampilkan payload dengan properti notification.
  // Tampilkan manual hanya untuk pesan data-only agar tidak muncul dua kali.
  if (payload.notification) return;

  const title = payload.data?.title || "Pesan baru ST.FASHION";
  const options = {
    body: payload.data?.body || "Ada pesan baru dari pelanggan.",
    icon: "./icon-192.png",
    badge: "./icon-192.png",
    data: { url: self.registration.scope + "admin.html" }
  };
  return self.registration.showNotification(title, options);
});

self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  const target = event.notification.data?.url || (self.registration.scope + "admin.html");
  event.waitUntil((async () => {
    const clientsList = await self.clients.matchAll({ type: "window", includeUncontrolled: true });
    for (const client of clientsList) {
      if ("focus" in client) {
        await client.focus();
        if ("navigate" in client) await client.navigate(target);
        return;
      }
    }
    if (self.clients.openWindow) await self.clients.openWindow(target);
  })());
});
