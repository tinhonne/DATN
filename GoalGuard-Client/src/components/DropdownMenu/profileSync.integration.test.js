import React from 'react';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { notification } from 'antd';
import DropdownAvatar from './dropdownMenu';
import Profile from '../../pages/Profile/profile';
import Chatbot from '../Chatbot/Chatbot';
import axiosClient from '../../apis/axiosClient';
import userApi from '../../apis/userApi';

const originalAdapter = axiosClient.defaults.adapter;
const initial = {
    id: 7, username: 'Original Name', email: 'test@example.test', phone: '0123456789',
    age: 23, gender: 'male', image: '/old-avatar.png', image_qr: '/qr.png',
};
const nameSelector = '.gg-client-account-name';

function envelope(config, result) {
    return Promise.resolve({
        config, status: 200, statusText: 'OK', headers: {},
        data: { code: 'SUCCESS', message: 'OK', result },
    });
}

beforeEach(() => {
    window.matchMedia = () => ({ matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {} });
    window.scrollTo = jest.fn();
    jest.spyOn(notification, 'success').mockImplementation(() => {});
    jest.spyOn(notification, 'error').mockImplementation(() => {});
    localStorage.setItem('token', 'test-token');
});

afterEach(() => {
    axiosClient.defaults.adapter = originalAdapter;
    localStorage.clear();
    jest.restoreAllMocks();
});

test.each(["isClient"])('saving a profile refreshes the mounted account menu for %s', async role => {
    let serverUser = { ...initial, role };
    localStorage.setItem('user', JSON.stringify(serverUser));
    axiosClient.defaults.adapter = jest.fn(config => {
        if (config.method === 'put') {
            serverUser = { ...serverUser, ...JSON.parse(config.data) };
            return envelope(config, 'Profile updated successfully');
        }
        return envelope(config, { user: serverUser });
    });
    const view = render(<MemoryRouter><DropdownAvatar /><Profile /></MemoryRouter>);
    const menu = view.container.querySelector(nameSelector);
    expect(menu.textContent).toBe(initial.username);
    await waitFor(() => expect(axiosClient.defaults.adapter).toHaveBeenCalled());
    await screen.findByText(initial.email, { exact: false });

    fireEvent.click(screen.getByRole('button', { name: /^Cập\ nhật\ hồ\ sơ$/ }));
    const field = await screen.findByDisplayValue(initial.username);
    const updated = 'Updated account name ABC';
    fireEvent.change(field, { target: { value: updated } });
    fireEvent.click(screen.getByRole('button', { name: /^Lưu\ thay\ đổi$/ }));

    await waitFor(() => expect(menu.textContent).toBe(updated));
    expect(menu.title).toBe(updated);
    expect(JSON.parse(localStorage.getItem('user')).username).toBe(updated);
    expect(axiosClient.defaults.adapter.mock.calls.some(([config]) =>
        config.method === 'put' && config.url.endsWith('/7'))).toBe(true);
    expect(localStorage.getItem('token')).toBe('test-token');
});

test('menu follows changes from another tab and keeps the complete name as its tooltip', async () => {
    const firstUser = { ...initial, role: ["isClient"][0] };
    localStorage.setItem('user', JSON.stringify(firstUser));
    axiosClient.defaults.adapter = config => envelope(config, { user: firstUser });
    const view = render(<MemoryRouter><DropdownAvatar /></MemoryRouter>);
    await act(async () => {});
    const longName = 'Long username '.repeat(12);
    act(() => {
        const updated = JSON.stringify({ ...firstUser, username: longName });
        localStorage.setItem('user', updated);
        window.dispatchEvent(new StorageEvent('storage', { key: 'user', newValue: updated }));
    });
    const name = view.container.querySelector(nameSelector);
    expect(name.textContent).toBe(longName);
    expect(name.title).toBe(longName);
});

test('a profile response from an old login cannot overwrite another session', async () => {
    localStorage.setItem('user', JSON.stringify(initial));
    let resolve;
    axiosClient.defaults.adapter = config => new Promise(done => {
        resolve = () => done({ config, status: 200, headers: {},
            data: { code: 'SUCCESS', message: 'OK', result: { user: initial } } });
    });
    const pending = userApi.getProfile();
    await waitFor(() => expect(resolve).toBeDefined());
    localStorage.setItem('token', 'new-token');
    localStorage.setItem('user', JSON.stringify({ id: 8, username: 'Next session' }));
    resolve();
    await pending;
    expect(JSON.parse(localStorage.getItem('user')).username).toBe('Next session');
});

test('the profile shows only the shared floating chatbot and it sends messages to the backend', async () => {
    localStorage.setItem('goalguard_chat_session', 'test-chat-session-123456789');
    axiosClient.defaults.adapter = jest.fn(config => {
        if (config.url === '/chatbot/history') return envelope(config, { messages: [] });
        if (config.url === '/chatbot/send') {
            return envelope(config, { reply: 'Court search reply', rateLimitRemaining: 9 });
        }
        return envelope(config, { user: initial });
    });

    const view = render(<MemoryRouter><Profile /><Chatbot /></MemoryRouter>);
    await screen.findByText(initial.email, { exact: false });
    expect(view.container.querySelector('.chat-box-card')).toBeNull();
    expect(view.container.querySelector('#chatInput')).toBeNull();
    expect(view.container.querySelectorAll('.chatbot-icon')).toHaveLength(1);

    fireEvent.click(view.container.querySelector('.chatbot-icon'));
    await waitFor(() => expect(axiosClient.defaults.adapter.mock.calls.some(([config]) =>
        config.url === '/chatbot/history')).toBe(true));
    const input = view.container.querySelector('.chatbot-footer input');
    fireEvent.change(input, { target: { value: 'Find a court' } });
    fireEvent.click(view.container.querySelector('.chatbot-footer button'));
    await screen.findByText('Court search reply');
    expect(axiosClient.defaults.adapter.mock.calls.some(([config]) =>
        config.url === '/chatbot/send' && JSON.parse(config.data).message === 'Find a court')).toBe(true);
});
