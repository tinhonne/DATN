// Carry only the court ID through login, never an arbitrary redirect URL.
export function loginPathForCourt(pathname) {
    const match = /^\/product-detail\/([1-9]\d*)\/?$/.exec(pathname);
    return match ? '/login?courtId=' + match[1] : '/login';
}

function selectedCourtId(search) {
    const id = new URLSearchParams(search).get('courtId');
    return /^[1-9]\d*$/.test(id) ? id : null;
}

export function courtQuery(search) {
    const id = selectedCourtId(search);
    return id ? '?courtId=' + id : '';
}

export function destinationAfterLogin(search) {
    const id = selectedCourtId(search);
    return id ? '/product-detail/' + id : '/home';
}
