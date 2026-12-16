// Layout follows the route immediately, even while the new photograph is decoding.
// The matched pattern keeps filters and individual order IDs on the same scene.
function scene(name, layout, focus, portrait, saturation = 0.7) {
  return { name, layout, focus, portrait, saturation }
}

export const scenes = {
  '/dashboard': scene('dashboard', 'immersive', '50% 51%', '56% 50%', 0.82),
  '/vehicles': scene('vehicles', 'panorama', '50% 76%', '58% 60%', 0.9),
  '/appointments': scene('appointments', 'center', '50% 55%', '50% 57%'),
  '/work-orders': scene('work-orders', 'reverse', '50% 53%', '54% 49%'),
  '/work-orders/:id': scene('order-detail', 'detail', '58% 35%', '58% 35%'),
  '/requisitions': scene('requisitions', 'spread', '50% 55%', '50% 50%', 0.55),
  '/quality': scene('quality', 'center', '50% 59%', '38% 52%', 0.47),
  '/settlements': scene('settlements', 'reverse', '50% 53%', '44% 50%', 0.83),
  '/parts': scene('parts', 'center', '50% 55%', '55% 50%', 0.38),
  '/inventory': scene('inventory', 'inline', '50% 41%', '50% 45%', 0.47),
  '/users': scene('users', 'panorama', '50% 46%', '76% 42%', 0.67),
  '/roles': scene('roles', 'center', '50% 59%', '50% 55%', 0.65),
  '/audit-logs': scene('audit-logs', 'spread', '50% 49%', '50% 50%'),
  '/profile': scene('profile', 'reverse', '50% 48%', '25% 50%'),
  '/403': scene('forbidden', 'closed', '50% 56%', '50% 55%', 0.42),
}
