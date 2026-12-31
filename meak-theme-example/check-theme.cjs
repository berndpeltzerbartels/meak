// Start :meak-theme-example:run first. Run with Node and Playwright installed.
const { chromium, firefox, webkit } = require('playwright');
const assert = require('node:assert/strict');

async function check(engine) {
    const browser = await engine.launch();
    try {
        const page = await browser.newPage({ locale: 'en-US' });
        page.setDefaultTimeout(5000);
        const errors = [];
        page.on('pageerror', error => errors.push(error.message));
        await page.goto('http://localhost:8080/app.html');
        const row = page.locator('tbody tr').filter({ hasText: 'John Doe' });
        await row.waitFor();
        const checkWidth = async () => {
            for (const width of [320, 390, 768, 1080, 1440]) {
                await page.setViewportSize({ width, height: 800 });
                assert.equal(await page.evaluate(() => document.documentElement.scrollWidth), width);
            }
        };
        await checkWidth();
        await row.getByText('Edit').click();
        assert.equal(await page.locator('#type').inputValue(), 'CUSTOMER');
        await checkWidth();
        await page.setViewportSize({ width: 390, height: 800 });
        const width = id => page.locator(id).evaluate(node => node.offsetWidth);
        assert.equal(await width('#firstName'), await width('#notes'));
        await page.getByText('Save contact').click();
        await row.getByText('Customer', { exact: true }).waitFor();
        await page.getByText('New contact').click();
        await page.getByText('Save contact').click();
        await page.locator('#firstName.error').waitFor();
        await checkWidth();
        assert.deepEqual(errors, []);
        console.log(engine.name(), 'OK');
    } finally {
        await browser.close();
    }
}

(async () => {
    for (const engine of [chromium, firefox, webkit]) await check(engine);
})();
