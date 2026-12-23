import { useEffect, useState } from 'react';

const USER_KEY = 'user';
const USER_CHANGED = 'goalguard:current-user-changed';

export function getCachedUser() {
    try {
        const user = JSON.parse(localStorage.getItem(USER_KEY));
        return user && typeof user === 'object' && !Array.isArray(user) ? user : null;
    } catch {
        return null;
    }
}

export function setCachedUser(user) {
    if (!user || typeof user !== 'object' || Array.isArray(user)) return;
    const value = JSON.stringify(user);
    if (localStorage.getItem(USER_KEY) === value) return;

    localStorage.setItem(USER_KEY, value);
    // The native storage event only reaches other tabs, not this tab.
    window.dispatchEvent(new Event(USER_CHANGED));
}

export function useCurrentUser() {
    const [user, setUser] = useState(getCachedUser);

    useEffect(() => {
        const refresh = () => setUser(getCachedUser());
        const onStorage = event => {
            if (event.key === USER_KEY || event.key === null) refresh();
        };
        window.addEventListener(USER_CHANGED, refresh);
        window.addEventListener('storage', onStorage);
        refresh();

        return () => {
            window.removeEventListener(USER_CHANGED, refresh);
            window.removeEventListener('storage', onStorage);
        };
    }, []);

    return user;
}
