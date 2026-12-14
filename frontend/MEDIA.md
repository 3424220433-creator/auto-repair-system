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
| silver.webp | [Santiago Vilchis](https://unsplash.com/photos/a-grey-porsche-gt3-rs-with-a-large-rear-spoiler-k9kfkhOZMbo). AI-assisted landscape expansion, garage background and illuminated tail lamp. Shared with the dashboard. |
| diagnostics.webp | [Porsche NewsTV, Ice Grey Metallic](https://newstv.porsche.com/en/article/220072.html), 220.96 s. Same wheel colour correction as the film. |
| repair.webp | [Jimmy Nilsson Masth](https://unsplash.com/photos/a-man-working-on-a-vehicle-with-a-wrench-HYCy1IHYUo0). Workshop photograph from Falun, Sweden. |
| quality.webp | [Porsche NewsTV, Nürburgring](https://newstv.porsche.com/en/article/226786.html), 28.32 s. Wheel inspection in the pit area. Reduced saturation on the page. |
| delivery.webp | [Niklas Neuwelt](https://unsplash.com/photos/a-sleek-grey-porsche-is-parked-indoors-vtA6s55rPUo). Indoor 992 GT3 RS with headlights on. |
| finish.webp | [D Panyukov](https://unsplash.com/photos/a-white-sports-car-driving-down-a-mountain-road-76Y_UEcLFoE). AI-assisted expansion of the mountain road and changes to the paint, wheels and decal colours. |

The service sequence uses original photographic material. The two expanded landscape images were edited with OpenAI ImageGen. The footage and stills show several different cars, so plates and some details vary.

## Sources and reuse

The four Unsplash originals are offered under the [Unsplash License](https://unsplash.com/license). Porsche footage and frames remain the property of their respective rightsholders. No redistribution or advertising license was obtained for this demo. Before public release or redistribution, replace those assets or obtain the necessary permission. See the [Porsche media notice](https://newsroom.porsche.com/en/legal-notice.html).

The REVLINE wordmark and interface icons are original SVGs. Manrope and Barlow Condensed are bundled locally via Fontsource under SIL OFL 1.1. Chinese text uses installed system fonts.
