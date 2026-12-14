# REVLINE · GT3 RS media

The frontend serves every asset from the local project. These edits are for the private course demo. The cars and workshops illustrate the service and have no affiliation with REVLINE.

## Opening film

[911 GT3 RS – Ice Grey Metallic](https://newstv.porsche.com/en/article/220072.html), Porsche AG / Porsche NewsTV, is the source for both silent H.264 cuts. Each cut has 450 frames at 25 fps. The desktop file is 1920 × 1080 and the portrait file is 920 × 1000. The website frames the film over black with a responsive mask. JPEG posters are the opening frames.

| Edit, seconds | Source, seconds | Shot |
| --- | --- | --- |
| 0–2.80 | 145.60–148.40 | Rear tracking close-up |
| 2.80–4.76 | 53.32–55.28 | Rear wing |
| 4.76–7.56 | 80.16–82.96 | Spinning front wheel |
| 7.56–8.64 | 148.40–149.48 | Headlight |
| 8.64–11.76 | 115.24–118.36 | Front three-quarter tracking |
| 11.76–16.40 | 30.76–35.40 | Low rear tracking and pull-away |
| 16.40–18.00 | 144.00–145.60 | Return to the opening take |

The source car has red wheels and side graphics. Selective colour grading gives those details a graphite finish while preserving the rear light strip. The last shot ends immediately before the first source frame. Keep the two cuts in sync with the wide-shot mask in `src/site/film.js`.

## Photographs and frames

| Local file in public/media | Source and treatment |
| --- | --- |
| silver.webp | [Santiago Vilchis](https://unsplash.com/photos/a-grey-porsche-gt3-rs-with-a-large-rear-spoiler-k9kfkhOZMbo). AI-assisted landscape expansion, garage background and illuminated tail lamp. |
| diagnostics.webp | [Porsche NewsTV, Ice Grey Metallic](https://newstv.porsche.com/en/article/220072.html), 220.96 s. Same wheel colour correction as the film. |
| repair.webp | [Jimmy Nilsson Masth](https://unsplash.com/photos/a-man-working-on-a-vehicle-with-a-wrench-HYCy1IHYUo0). Workshop photograph from Falun, Sweden. |
| quality.webp | [Porsche NewsTV, Nürburgring](https://newstv.porsche.com/en/article/226786.html), 28.32 s. Wheel inspection in the pit area. Reduced saturation on the page. |
| delivery.webp | [Niklas Neuwelt](https://unsplash.com/photos/a-sleek-grey-porsche-is-parked-indoors-vtA6s55rPUo). Indoor 992 GT3 RS with headlights on. |
| cockpit.webp | [Porsche NewsTV, Ice Grey Metallic](https://newstv.porsche.com/en/article/220072.html), 282.12 s. Local WebP still of the GT3 RS seat and carbon shell for the sign-in and registration section. |
| finish.webp | [D Panyukov](https://unsplash.com/photos/a-white-sports-car-driving-down-a-mountain-road-76Y_UEcLFoE). AI-assisted expansion of the mountain road and changes to the paint, wheels and decal colours. |

The service sequence uses original photographic material. The two expanded landscape images were edited with OpenAI ImageGen. The footage and stills show several different cars, so plates and some details vary.

## Sources and reuse

The Unsplash originals are offered under the [Unsplash License](https://unsplash.com/license). Porsche footage and frames remain the property of their respective rightsholders. No redistribution or advertising license was obtained for this demo. Before public release or redistribution, replace those assets or obtain the necessary permission. See the [Porsche media notice](https://newsroom.porsche.com/en/legal-notice.html).

The REVLINE wordmark and interface icons are original SVGs. [Nunito](https://fontsource.org/fonts/nunito) is bundled locally via Fontsource under SIL OFL 1.1 (see [license](./public/fonts/Nunito-OFL.txt)). Chinese text uses installed system fonts.

## V3 workspace photography

Each protected route uses one local WebP still under `public/media/workspace`. The views use CSS masks, focal positions and reduced saturation. The workspace photographs have no generative edits. The dashboard uses a workshop photograph in place of the V2 welcome banner.

| File | Original photograph or film frame |
| --- | --- |
| dashboard.webp | [Rafael Hoyos Weht](https://unsplash.com/photos/a-man-working-on-a-car-in-a-garage-73rRn7k37Lg) · Unsplash |
| work-orders.webp | [CONNOR BOTTS](https://unsplash.com/photos/a-car-is-being-worked-on-in-a-garage-wacb2ChxA4k) · Unsplash |
| order-detail.webp | [Jimmy Nilsson Masth](https://unsplash.com/photos/a-person-in-black-gloves-working-on-a-car-ekfueZznN1o) · Unsplash |
| requisitions.webp | [Vladislav Klapin](https://unsplash.com/photos/a-set-of-metal-wrenches-in-a-toolbox-pMRBBWD7Xyk) · Unsplash |
| settlements.webp | [Reynier Carl](https://unsplash.com/photos/hand-holding-car-key-in-front-of-black-porsche-qG6xhY4jKk8) · Unsplash |
| parts.webp | [Adem Percem](https://unsplash.com/photos/close-up-view-of-a-complex-engine-mechanism-X0O5qtzQ91o) · Unsplash |
| inventory.webp | [AFINIS Group](https://unsplash.com/photos/a-bunch-of-tires-are-stacked-on-a-shelf-IN0uI_T0vMs) · Unsplash |
| users.webp | [BHARAT VISHAWAKARMA](https://unsplash.com/photos/auto-mechanic-working-in-a-service-garage-rml9rMBCI70) · Unsplash |
| roles.webp | [Fabio Sasso](https://unsplash.com/photos/a-parking-garage-with-lights-on-and-a-car-parked-underneath-Fi1XqtMAESw) · Unsplash |
| forbidden.webp | [the blowup](https://unsplash.com/photos/gray-roll-up-door-closed-Jbp6RxDZITU) · Unsplash |
| vehicles.webp | [Porsche NewsTV](https://newstv.porsche.com/en/article/220072.html) · 205.04 s |
| appointments.webp | [Porsche NewsTV](https://newstv.porsche.com/en/article/220072.html) · 16.52 s |
| profile.webp | [Porsche NewsTV](https://newstv.porsche.com/en/article/220072.html) · 254 s |
| audit-logs.webp | [Porsche NewsTV](https://newstv.porsche.com/en/article/220072.html) · 260 s |
| quality.webp | [Porsche NewsTV](https://newstv.porsche.com/en/article/226786.html) · 30.12 s |

## V6 illustrations

[Workshop drawings and generation prompts](./STUDIES.md) cover the ten local WebP illustrations used below the service lists and in the two workflow sections.
