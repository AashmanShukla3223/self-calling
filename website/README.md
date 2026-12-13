# Self Calling website

Marketing landing page for the Self Calling Android app.

- **Stack:** React + Vite
- **Design:** Material Design 2015 x 2018 blend using the app palette
  (navy `#101923`, green `#00DFA0`)
- **Hosting:** Vercel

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

## Deploying to Vercel

1. Import this repository in Vercel.
2. Set the project **Root Directory** to `website`.
3. Framework preset: **Vite** (build `npm run build`, output `dist`).

`vercel.json` already pins the framework, build command and output directory,
so only the root directory needs to be set in the project settings.
