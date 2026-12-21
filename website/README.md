# Tikk Website

Static download & showcase site for **Tikk** (`https://ace4o4.github.io/tikk/`).
Zero trackers, zero analytics, zero third-party CDNs, self-hosted `woff2` fonts.

## Run locally
```bash
cd website
npm install
npm run dev
```

## Build
```bash
npm run build
```
Outputs static files to `website/dist/`.

## Swap real app screenshots
Drop your PNG screenshots into `website/assets/screenshots/` with these names:
- `home-light.png`
- `home-dark.png`
- `stats.png`
- `plans.png`
- `island.png`
- `playground.png`

Re-running `npm run build` automatically converts them to WebP in `public/screenshots/`.

## Custom domain
1. Add a `website/public/CNAME` file containing your domain (e.g. `tikk.app`).
2. Build with `BASE_PATH=/ npm run build` (and update `BASE_PATH: /` in `.github/workflows/deploy-site.yml`).

