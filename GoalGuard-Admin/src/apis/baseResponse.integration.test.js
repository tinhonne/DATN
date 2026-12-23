import axiosClient from './axiosClient';
import userApi from './userApi';
import { notification } from 'antd';

const success = result => ({ code: 'SUCCESS', message: 'OK', result });
const adapterFor = body => config => Promise.resolve({
    config, status: 200, statusText: 'OK', headers: {}, data: body,
});

afterEach(() => {
    jest.restoreAllMocks();
    localStorage.clear();
});

test.each([[[]], [[{ id: 1 }]], [0], [false], [null], [''], [{ items: [], total: 0 }]])(
    'returns the result exactly without losing empty/falsy values: %p',
    async result => {
        await expect(axiosClient.get('/sample', { adapter: adapterFor(success(result)) }))
            .resolves.toEqual(result);
    }
);

test('preserves authentication and existing payload fields for the three account roles', async () => {
    for (const role of ['isClient', 'isAdmin', 'isSeller']) {
        const user = { id: 1, role, status: 'active' };
        const token = 'token-' + role;
        const adapter = jest.fn(adapterFor(success({ user, token, status: true })));
        const previous = axiosClient.defaults.adapter;
        axiosClient.defaults.adapter = adapter;
        try {
            const response = await userApi.login('test@example.test', 'test-password');
            expect(response.user.role).toBe(role);
            expect(response.token).toBe(token);
            if (["isAdmin", "isSeller"].includes(role)) {
                expect(localStorage.getItem('token')).toBe(token);
                const profileAdapter = jest.fn(adapterFor(success({ user })));
                await expect(axiosClient.get('/user/profile', { adapter: profileAdapter }))
                    .resolves.toEqual({ user });
                expect(profileAdapter.mock.calls[0][0].headers.Authorization).toBe(token);
            } else {
                expect(localStorage.getItem('token')).toBeNull();
            }
        } finally {
            axiosClient.defaults.adapter = previous;
            localStorage.clear();
        }
    }
});

test('rejects a malformed or unsuccessful API envelope even on HTTP 200', async () => {
    jest.spyOn(notification, 'error').mockImplementation(() => {});
    for (const body of [{ user: {} }, { code: 'SUCCESS' }, { code: 'INVALID_INPUT', message: 'Invalid', result: null }]) {
        await expect(axiosClient.get('/sample', { adapter: adapterFor(body) })).rejects.toMatchObject({
            response: { data: body },
        });
    }
});

test('retains the backend error envelope and HTTP status', async () => {
    jest.spyOn(notification, 'error').mockImplementation(() => {});
    const error = {
        response: { status: 403, data: { code: 'FORBIDDEN', message: 'Denied', result: null } },
    };
    await expect(axiosClient.get('/sample', { adapter: () => Promise.reject(error) }))
        .rejects.toBe(error);
});
