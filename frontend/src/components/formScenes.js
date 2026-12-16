// Single source of truth for all 24 unique REVLINE form and dialog visuals.
// Files live under frontend/public/media/forms/ and load on demand when a scene opens.
function scene(name, kind, focus = '50% 42%', bannerFocus = '50% 38%', saturation = 0.72) {
  return {
    name,
    src: `/media/forms/${name}.webp`,
    kind,
    focus,
    bannerFocus,
    saturation,
  }
}

export const formScenes = {
  // Standard split-screen modals — documentary photography (12)
  vehicle: scene('vehicle', 'photo', '48% 52%', '50% 42%', 0.86),
  appointment: scene('appointment', 'photo', '50% 48%', '50% 42%', 0.86),
  consume: scene('consume', 'photo', '50% 44%', '50% 38%', 0.82),
  'qr-pass': scene('qr-pass', 'photo', '48% 44%', '50% 40%', 0.84),
  'work-order': scene('work-order', 'photo', '50% 44%', '50% 40%', 0.84),
  assign: scene('assign', 'photo', '48% 42%', '50% 38%', 0.8),
  'repair-log': scene('repair-log', 'photo', '48% 44%', '50% 40%', 0.82),
  quality: scene('quality', 'photo', '48% 42%', '50% 38%', 0.84),
  settlement: scene('settlement', 'photo', '48% 44%', '50% 40%', 0.82),
  payment: scene('payment', 'photo', '48% 42%', '50% 38%', 0.84),
  part: scene('part', 'photo', '48% 42%', '50% 38%', 0.82),
  'stock-in': scene('stock-in', 'photo', '50% 42%', '50% 38%', 0.8),

  // Wide top-banner modals — documentary photography (4)
  quote: scene('quote', 'photo', '60% 34%', '60% 36%', 0.86),
  requisition: scene('requisition', 'photo', '62% 52%', '62% 50%', 0.84),
  'return-parts': scene('return-parts', 'photo', '60% 42%', '60% 44%', 0.82),
  'vehicle-history': scene('vehicle-history', 'photo', '65% 42%', '65% 44%', 0.86),

  // Inline profile & public registration — documentary photography (2)
  'profile-info': scene('profile-info', 'photo', '48% 42%', '50% 40%', 0.86),
  register: scene('register', 'photo', '22% 46%', '26% 42%', 0.86),

  // Governance & rejection modals — monochrome rough silver-pencil studies (6)
  'reject-appointment': scene('reject-appointment', 'sketch', '50% 42%', '50% 44%', 1),
  'reject-quote': scene('reject-quote', 'sketch', '50% 42%', '50% 44%', 1),
  user: scene('user', 'sketch', '50% 40%', '50% 42%', 1),
  role: scene('role', 'sketch', '50% 42%', '50% 44%', 1),
  permissions: scene('permissions', 'sketch', '50% 44%', '50% 46%', 1),
  'profile-password': scene('profile-password', 'sketch', '50% 42%', '50% 44%', 1),
}

export function getFormScene(key) {
  return key && Object.hasOwn(formScenes, key) ? formScenes[key] : null
}
