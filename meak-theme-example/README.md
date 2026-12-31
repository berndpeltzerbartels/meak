# Contact manager

Run `./gradlew :meak-theme-example:run` from the framework root and open
[the example](http://localhost:8080/app.html). The example uses in-memory data.

For the optional browser check, install Playwright in a temporary directory and run the test from the framework root
while the example is running. Use a fresh example instance with its original sample contacts.

```sh
tools=$(mktemp -d)
npm install --prefix "$tools" playwright
"$tools/node_modules/.bin/playwright" install chromium firefox webkit
NODE_PATH="$tools/node_modules" node meak-theme-example/check-theme.cjs
```

The check opens a customer, checks the selected type, saves it, and submits an empty form to exercise validation.
It checks page width at 320, 390, 768, 1080 and 1440 CSS pixels.
