import { notification } from 'antd';
import { handleApiError, interceptApiError } from './apiError';

jest.mock('antd', () => ({ notification: { error: jest.fn() } }));

const failure = (code, status = 400, token = 'current') => ({
    config: { method: 'post', headers: { Authorization: token } },
    response: { status, data: { code, message: 'Server message' } },
});
const form = {
    getFieldsValue: () => ({ phoneNo: undefined, id_areas: undefined, currentPassword: '' }),
    setFields: jest.fn(),
};

beforeEach(() => {
    jest.clearAllMocks();
    localStorage.clear();
    localStorage.setItem('token', 'current');
    localStorage.setItem('user', '{}');
});

test('groups field messages and reports only unmapped errors in a notification', () => {
    const error = failure('INVALID_INPUT');
    error.response.data.result = { errors: [
        { field: 'areaId', message: 'A' }, { field: 'areaId', message: 'B' },
        { field: null, message: 'C' },
    ] };
    interceptApiError(error);
    handleApiError(error, form);
    expect(form.setFields).toHaveBeenCalledWith([{ name: 'id_areas', errors: ['A', 'B'] }]);
    expect(notification.error).toHaveBeenCalledTimes(1);
    expect(notification.error).toHaveBeenCalledWith(expect.objectContaining({ description: 'C' }));
});

test.each([
    ['INCORRECT_OLD_PASSWORD', 401, 'currentPassword'],
    ['PHONE_EXISTED', 409, 'phoneNo'],
])('%s stays inline and preserves login', (code, status, name) => {
    const error = failure(code, status);
    interceptApiError(error);
    handleApiError(error, form);
    expect(form.setFields).toHaveBeenCalledWith([{ name, errors: ['Server message'] }]);
    expect(notification.error).not.toHaveBeenCalled();
    expect(localStorage.getItem('token')).toBe('current');
});

test('expired token clears only the current login and redirects once', () => {
    const location = window.location;
    const replace = jest.fn();
    delete window.location;
    window.location = { pathname: '/home', replace };
    try {
        localStorage.setItem('cart', 'saved');
        interceptApiError(failure('UNAUTHENTICATED', 401, 'old'));
        expect(localStorage.getItem('token')).toBe('current');
        interceptApiError(failure('UNAUTHENTICATED', 401));
        interceptApiError(failure('UNAUTHENTICATED', 401));
        expect(localStorage.getItem('user')).toBeNull();
        expect(localStorage.getItem('token')).toBeNull();
        expect(localStorage.getItem('cart')).toBe('saved');
        expect(replace).toHaveBeenCalledTimes(1);
        expect(replace).toHaveBeenCalledWith('/login');
    } finally {
        window.location = location;
    }
});

test.each([['INVALID_CREDENTIALS', 401], ['FORBIDDEN', 403], ['RESET_EMAIL_FAILED', 503]])(
    '%s shows the backend message once without logout', (code, status) => {
        const error = failure(code, status);
        interceptApiError(error);
        handleApiError(error, form);
        expect(notification.error).toHaveBeenCalledTimes(1);
        expect(notification.error).toHaveBeenCalledWith(expect.objectContaining({ message: 'Server message' }));
        expect(localStorage.getItem('token')).toBe('current');
    }
);

test('network failure uses one keyed notification', () => {
    const error = { isAxiosError: true };
    interceptApiError(error);
    handleApiError(error);
    expect(notification.error).toHaveBeenCalledTimes(1);
    expect(notification.error).toHaveBeenCalledWith(expect.objectContaining({ key: 'api-unavailable' }));
});

test('court confirmation and cancelled requests do not trigger notifications', () => {
    interceptApiError(failure('COURT_HAS_BOOKINGS', 409));
    interceptApiError({ __CANCEL__: true });
    expect(notification.error).not.toHaveBeenCalled();
});
