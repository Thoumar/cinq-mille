/**
 * Service worker minimal — juste ce qu'il faut pour que l'app s'ouvre sans réseau.
 *
 * Stratégie : « réseau d'abord » pour les navigations, le manifeste et le favicon,
 * « cache d'abord » pour les ressources versionnées de Next.
 *
 * Aucune donnée de partie ne passe ici : elle vit dans localStorage.
 */

const CACHE = 'cinq-mille-v1'

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.add('/')).catch(() => {}))
  self.skipWaiting()
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.filter((key) => key !== CACHE).map((key) => caches.delete(key))))
      .then(() => self.clients.claim()),
  )
})

self.addEventListener('fetch', (event) => {
  const { request } = event
  if (request.method !== 'GET') return
  const url = new URL(request.url)
  if (url.origin !== self.location.origin) return

  const metadata = url.pathname === '/manifest.webmanifest' || url.pathname === '/favicon.ico'
  if (metadata || request.mode === 'navigate') {
    const key = metadata ? request : '/'
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (!response.ok) return response
          const copy = response.clone()
          void caches.open(CACHE).then((cache) => cache.put(key, copy))
          return response
        })
        .catch(async () => (await caches.match(key)) ?? Response.error()),
    )
    return
  }

  event.respondWith(
    caches.match(request).then(
      (hit) =>
        hit ??
        fetch(request).then((response) => {
          if (response.ok && response.type === 'basic') {
            const copy = response.clone()
            void caches.open(CACHE).then((cache) => cache.put(request, copy))
          }
          return response
        }),
    ),
  )
})
