// Based on https://github.com/ionic-team/prettier-config/blob/v1.0.1/index.js
module.exports = {
  arrowParens: 'avoid',
  bracketSpacing: true,
  jsxSingleQuote: false,
  quoteProps: 'consistent',
  semi: true,
  singleQuote: true,
  tabWidth: 2,
  trailingComma: 'all',
  printWidth: 120,
  plugins: ['prettier-plugin-java'],
  overrides: [
    {
      files: ['*.java'],
      options: {
        printWidth: 140,
        tabWidth: 4,
        useTabs: false,
        trailingComma: 'none',
      },
    },
  ],
};
