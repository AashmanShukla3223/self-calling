# Self Calling website

Marketing landing page for the Self Calling Android app.

- **Stack:** React + Vite
- **Design:** Material Design 2015 x 2018 blend using the app palette
  (navy `#101923`, green `#00DFA0`)
- **Hosting:** GitHub Pages (Vercel config is kept as an alternative)

## Development

```bash
npm install
npm run dev
```

## Build

```bash
npm run build
npm run preview
```

The production output is written to `dist/`.

## Deploying to GitHub Pages

The `.github/workflows/website.yml` workflow builds this directory and deploys
it with GitHub Pages whenever `website/` changes on `main` (or on manual
dispatch). The Vite `base` path is taken from the Pages configuration, so the
project URL (`https://<owner>.github.io/<repo>/`) resolves assets correctly.

One-time setup: in the repository settings, set **Pages -> Build and
deployment -> Source** to **GitHub Actions**.

## Deploying to Vercel (alternative)

1. Import this repository in Vercel.
2. Set the project **Root Directory** to `website`.
3. Framework preset: **Vite** (build `npm run build`, output `dist`).

`vercel.json` already pins the framework, build command and output directory,
so only the root directory needs to be set in the project settings.
