import { defineConfig } from "allure";

export default defineConfig({
  name: "Kakum Lodge API tests",
  output: "./allure-report",
  plugins: {
    awesome: {
      options: {
        singleFile: true,
        reportLanguage: "en",
      },
    },
  },
});
