class LogoutButtonHandler extends TagHandler {
    constructor(button) {
        super(button);
        button.setAttribute('type', 'button');
        button.addEventListener('click', async event => {
            event.preventDefault();
            button.disabled = true;
            try {
                const response = await fetch('/meak/auth/logout', {
                    method: 'POST', credentials: 'same-origin', redirect: 'error',
                    headers: { 'X-Meak-Logout': '1' }
                });
                if (response.status !== 204) throw new Error('HTTP ' + response.status);
                window.location.replace('/');
            } catch (failure) {
                button.disabled = false;
                reportError('Sign out failed. Please try again.', failure);
            }
        });
    }

    refresh(data) {
        return this.refreshDescendantHandlers(data);
    }
}
