// xt:navigation renders its own logo. Keep the fallback for hand-written theme navigation.
eventListenerRegistry.addEventListener(EventType.PAGE_LOADED, function() {
    var nav = document.querySelector('nav.nav:not([data-no-logo])');
    if (!nav || nav.querySelector('.logo')) {
        return;
    }

    var logo = document.createElement('div');
    logo.classList.add('logo');
    var image = document.createElement('img');
    image.alt = 'Logo';
    image.onerror = function() {
        image.onerror = null;
        image.src = '/default-theme-logo.svg';
        image.alt = 'MEAK';
    };
    image.src = '/theme-logo.svg';
    logo.appendChild(image);
    nav.insertBefore(logo, nav.firstChild);
});
