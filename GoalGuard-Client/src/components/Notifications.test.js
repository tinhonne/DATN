import React from 'react';
import { fireEvent, render, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { NotificationBell, NotificationPage } from './Notifications';
import api from '../apis/notificationApi';

jest.mock('../apis/notificationApi', () => ({
    list: jest.fn(), count: jest.fn(), detail: jest.fn(), read: jest.fn(), readAll: jest.fn(),
}));

const notice = { id: 12, title: 'Test notice', summary: 'Preview', type: 'SYSTEM', createdAt: '2026-12-23T10:00:00' };
beforeEach(() => {
    window.matchMedia = () => ({ matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {} });
    api.list.mockResolvedValue({ items: [notice], total: 7, unreadCount: 7 });
    api.count.mockResolvedValue(7);
    api.read.mockResolvedValue({});
    api.readAll.mockResolvedValue({});
    localStorage.setItem('token', 'fixture');
});
afterEach(() => { localStorage.clear(); jest.clearAllMocks(); });

test('guest does not request a private inbox', () => {
    localStorage.clear();
    const view = render(<NotificationBell />);
    expect(view.queryByRole('button')).toBeNull();
    expect(api.count).not.toHaveBeenCalled();
});

test('opening the bell fetches five items and opening a detail marks just that item', async () => {
    api.detail.mockResolvedValue({ ...notice, content: 'Content from detail' });
    const view = render(<MemoryRouter><NotificationBell /></MemoryRouter>);
    fireEvent.click(view.getByRole('button', { name: 'Thông báo' }));
    const title = await view.findByText('Test notice', {}, { timeout: 5000 });
    expect(api.list).toHaveBeenCalledWith(expect.objectContaining({ size: 5, page: 0 }));
    expect(view.getByText('Xem thêm')).toBeTruthy();
    expect(api.read).not.toHaveBeenCalled();
    fireEvent.click(title);
    await view.findByText('Content from detail');
    expect(api.read).toHaveBeenCalledWith(12);
});

test('inbox loads 20 per page and supports bulk read', async () => {
    const view = render(<MemoryRouter><NotificationPage /></MemoryRouter>);
    await view.findByText('Preview');
    expect(api.list).toHaveBeenCalledWith(expect.objectContaining({ size: 20 }));
    fireEvent.click(view.getByText('Đánh dấu tất cả đã đọc'));
    await waitFor(() => expect(api.readAll).toHaveBeenCalledTimes(1));
});

test('displays the custom name and marks the notification as read', async () => {
    const custom = { ...notice, type: 'CUSTOM_NOTI', customTypeName: 'Lịch thi đấu' };
    api.list.mockResolvedValue({ items: [custom], total: 1, unreadCount: 1 });
    api.detail.mockResolvedValue({ ...custom, content: 'Nội dung tùy chỉnh' });
    const view = render(<MemoryRouter><NotificationPage /></MemoryRouter>);
    expect(await view.findByText(/Lịch thi đấu/)).toBeVisible();
    fireEvent.click(view.getByText(custom.title));
    await view.findByText('Nội dung tùy chỉnh');
    expect(view.getAllByText(/Lịch thi đấu/)).toHaveLength(2);
    expect(api.read).toHaveBeenCalledWith(custom.id);
});
