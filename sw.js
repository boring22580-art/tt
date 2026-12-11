/* SOLIS & LUNA - service worker
   Keeps the site installable and shows the last saved page if the phone is offline.
   Everything except page loads goes straight to the network, so site updates always show up. */

const CACHE = 'solis-luna-shell-v1';
const SHELL = '/';

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE)
      .then((cache) => cache.add(new Request(SHELL, { cache: 'reload' })))
      .catch(() => {})
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET' || req.mode !== 'navigate') return;

  event.respondWith(
    fetch(req)
      .then((res) => {
        const copy = res.clone();
        caches.open(CACHE).then((cache) => cache.put(SHELL, copy)).catch(() => {});
        return res;
      })
      .catch(() => caches.match(SHELL).then((cached) => cached || Response.error()))
  );
});
