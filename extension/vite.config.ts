import {
  cpSync,
  copyFileSync,
  existsSync,
  mkdirSync,
  readFileSync,
  rmSync,
  writeFileSync,
} from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { defineConfig } from "vitest/config";

const __dirname = dirname(fileURLToPath(import.meta.url));

function flattenHtml(dist: string, nestedRelative: string, outName: string) {
  const nested = resolve(dist, nestedRelative);
  if (!existsSync(nested)) {
    return;
  }
  let html = readFileSync(nested, "utf8");
  html = html.replace(/(src|href)="(?:\.\/|\.\.\/)*assets\//g, '$1="./assets/');
  html = html.replace(/(src|href)="\/assets\//g, '$1="./assets/');
  writeFileSync(resolve(dist, outName), html);
}

function copyStaticAssets() {
  return {
    name: "verso-copy-static",
    closeBundle() {
      const dist = resolve(__dirname, "dist");
      mkdirSync(dist, { recursive: true });
      copyFileSync(resolve(__dirname, "manifest.json"), resolve(dist, "manifest.json"));
      const iconsSrc = resolve(__dirname, "public/icons");
      if (existsSync(iconsSrc)) {
        cpSync(iconsSrc, resolve(dist, "icons"), { recursive: true });
      }
      flattenHtml(dist, "src/popup/popup.html", "popup.html");
      flattenHtml(dist, "src/sidepanel/sidepanel.html", "sidepanel.html");
      const nestedSrc = resolve(dist, "src");
      if (existsSync(nestedSrc)) {
        rmSync(nestedSrc, { recursive: true, force: true });
      }
    },
  };
}

export default defineConfig({
  base: "./",
  build: {
    outDir: "dist",
    emptyOutDir: true,
    sourcemap: true,
    modulePreload: false,
    rollupOptions: {
      input: {
        background: resolve(__dirname, "src/background/service-worker.ts"),
        popup: resolve(__dirname, "src/popup/popup.html"),
        sidepanel: resolve(__dirname, "src/sidepanel/sidepanel.html"),
      },
      output: {
        entryFileNames: (chunk) => {
          if (chunk.name === "background") {
            return "background.js";
          }
          return "assets/[name]-[hash].js";
        },
        chunkFileNames: "assets/[name]-[hash].js",
        assetFileNames: "assets/[name]-[hash][extname]",
      },
    },
  },
  plugins: [copyStaticAssets()],
  test: {
    environment: "jsdom",
    include: ["tests/**/*.test.ts"],
  },
});
