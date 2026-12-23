import { courtQuery, destinationAfterLogin, loginPathForCourt } from './courtNavigation';

test('registration preserves only the selected court through both redirects', () => {
    const registerSearch = courtQuery('?courtId=7&other=ignored');
    expect(registerSearch).toBe('?courtId=7');
    expect(destinationAfterLogin(courtQuery(registerSearch))).toBe('/product-detail/7');
});

test.each(['7', '18'])('returns to court %s after login', id => {
    const court = '/product-detail/' + id;
    const login = new URL(loginPathForCourt(court), 'http://localhost');
    expect(login.pathname).toBe('/login');
    expect(destinationAfterLogin(login.search)).toBe(court);
});

test.each(['', '?courtId=0', '?courtId=../profile', '?courtId=https://example.org'])(
    'defaults to home without a valid court ID (%s)', search => {
        expect(destinationAfterLogin(search)).toBe('/home');
        expect(courtQuery(search)).toBe('');
    }
);

test('login from another page carries no court selection', () => {
    expect(loginPathForCourt('/product-list/1')).toBe('/login');
});
