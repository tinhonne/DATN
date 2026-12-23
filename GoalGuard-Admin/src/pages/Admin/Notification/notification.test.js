import React from 'react';
import { fireEvent, render, waitFor } from '@testing-library/react';
import NotificationManagement from './notification';
import api from '../../../apis/notificationApi';

jest.mock('../../../apis/notificationApi', () => ({ sent: jest.fn(), sentRecipients: jest.fn(), sentEmailSuggestions: jest.fn(), send: jest.fn() }));

const defaults = { page: 0, size: 10, sort: 'NEWEST' };
beforeEach(() => api.sentEmailSuggestions.mockResolvedValue([]));

test.each(['isAdmin', 'isSeller'])('%s can toggle sent details from the row without an expand icon', async role => {
    window.matchMedia = () => ({ matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {} });
    localStorage.setItem('user', JSON.stringify({ role }));
    api.sent.mockResolvedValue({ items: [
        { id: 1, title: 'Giải mùa hè', content: 'Lịch thi đấu', recipientCount: 12, type: 'TOURNAMENT' },
        { id: 2, title: 'Ưu đãi cuối tuần', content: 'Giảm giá đặt sân', recipientCount: 6, type: 'PROMOTION', role: 'isClient' },
    ], total: 2 });
    api.sentRecipients.mockResolvedValue({ items: [{ id: 9, username: 'Khách thử nghiệm', email: 'customer@example.test' }], total: 12 });
    const view = render(<NotificationManagement />);
    const title = await view.findByText('Giải mùa hè', {}, { timeout: 5000 });
    expect(api.sent).toHaveBeenCalledTimes(1);
    expect(api.sent).toHaveBeenCalledWith(defaults);
    expect(view.getByPlaceholderText('Từ ngày')).toHaveValue('');
    expect(view.getByPlaceholderText('Đến ngày')).toHaveValue('');
    const row = title.closest('tr');
    const secondRow = view.getByText('Ưu đãi cuối tuần').closest('tr');
    expect(row.querySelector('.ant-table-row-expand-icon')).toBeNull();
    expect(row.getAttribute('aria-expanded')).toBe('false');
    expect(api.sentRecipients).not.toHaveBeenCalled();
    fireEvent.click(view.getByText('12'));
    expect(view.getByText('Lịch thi đấu')).toBeVisible();
    expect(view.getByText('Nội dung thông báo')).toBeVisible();
    expect(await view.findByText('customer@example.test')).toBeVisible();
    expect(view.getByText('Khách thử nghiệm')).toBeVisible();
    expect(api.sentRecipients).toHaveBeenCalledWith(1, { page: 0, size: 10 });
    expect(row).toHaveClass('sent-notice-row-open');
    expect(secondRow).not.toHaveClass('sent-notice-row-open');
    expect(row.getAttribute('aria-expanded')).toBe('true');
    fireEvent.click(title);
    expect(row.getAttribute('aria-expanded')).toBe('false');
    fireEvent.keyDown(row, { key: 'Enter' });
    expect(row.getAttribute('aria-expanded')).toBe('true');
    fireEvent.keyDown(row, { key: ' ' });
    expect(row.getAttribute('aria-expanded')).toBe('false');
    fireEvent.click(title);
    fireEvent.click(secondRow);
    expect(row.getAttribute('aria-expanded')).toBe('false');
    expect(row).not.toHaveClass('sent-notice-row-open');
    expect(secondRow.getAttribute('aria-expanded')).toBe('true');
    expect(secondRow).toHaveClass('sent-notice-row-open');
    expect(view.getByText('Lịch thi đấu')).not.toBeVisible();
    expect(view.getByText('Giảm giá đặt sân')).toBeVisible();
    expect(api.sentRecipients).not.toHaveBeenCalledWith(2, expect.anything());
});

test('search and reset request the first page with the selected filters', async () => {
    window.matchMedia = () => ({ matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {} });
    api.sent.mockResolvedValue({ items: [], total: 0 });
    const view = render(<NotificationManagement />);
    await waitFor(() => expect(api.sent).toHaveBeenCalledWith(defaults));
    expect(api.sent).toHaveBeenCalledTimes(1);
    expect(view.getByPlaceholderText('Từ ngày')).toHaveValue('');
    expect(view.getByPlaceholderText('Đến ngày')).toHaveValue('');
    fireEvent.change(view.getByLabelText('Từ khóa'), { target: { value: '  customer@example.test  ' } });
    fireEvent.mouseDown(view.getByLabelText('Loại'));
    fireEvent.click(await view.findByText('Khuyến mãi'));
    fireEvent.mouseDown(view.getByLabelText('Đối tượng'));
    fireEvent.click(await view.findByText('Theo tài khoản'));
    fireEvent.mouseDown(view.getByLabelText('Sắp xếp ngày gửi'));
    fireEvent.click(await view.findByText('Cũ nhất'));
    fireEvent.click(view.getByRole('button', { name: 'Tìm kiếm' }));
    await waitFor(() => expect(api.sent).toHaveBeenCalledWith(expect.objectContaining({
        ...defaults, keyword: 'customer@example.test', type: 'PROMOTION', audience: 'ACCOUNT', sort: 'OLDEST'
    })));
    fireEvent.click(view.getByRole('button', { name: 'Đặt lại' }));
    await waitFor(() => expect(api.sent).toHaveBeenLastCalledWith(defaults));
    expect(view.getByPlaceholderText('Từ ngày')).toHaveValue('');
    expect(view.getByPlaceholderText('Đến ngày')).toHaveValue('');
});

test('typing part of an email suggests matching recipients and sends the full selected address', async () => {
    window.matchMedia = () => ({ matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {} });
    api.sent.mockResolvedValue({ items: [], total: 0 });
    api.sentEmailSuggestions.mockResolvedValue([{ id: 9, email: 'customer@example.test' }]);
    const view = render(<NotificationManagement />);
    await waitFor(() => expect(api.sent).toHaveBeenCalledWith(defaults));
    const keyword = view.getByLabelText('Từ khóa');
    fireEvent.focus(keyword);
    fireEvent.change(keyword, { target: { value: 'c' } });
    expect(api.sentEmailSuggestions).not.toHaveBeenCalled();
    fireEvent.change(keyword, { target: { value: 'cust' } });
    await waitFor(() => expect(api.sentEmailSuggestions).toHaveBeenCalledWith('cust'));
    fireEvent.click(await view.findByText('customer@example.test', { selector: '.ant-select-item-option-content' }));
    expect(keyword).toHaveValue('customer@example.test');
    expect(api.sent).toHaveBeenCalledTimes(1);
    fireEvent.click(view.getByRole('button', { name: 'Tìm kiếm' }));
    await waitFor(() => expect(api.sent).toHaveBeenLastCalledWith(expect.objectContaining({
        keyword: 'customer@example.test',
    })));
});


test.each(['isAdmin', 'isSeller'])('%s can send a custom notification type', async role => {
    window.matchMedia = () => ({ matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {} });
    localStorage.setItem('user', JSON.stringify({ role }));
    api.sent.mockResolvedValue({ items: [], total: 0 });
    api.send.mockResolvedValue({ recipientCount: 1 });
    const view = render(<NotificationManagement />);
    await waitFor(() => expect(api.sent).toHaveBeenCalled());
    fireEvent.click(view.getByText('Tạo thông báo'));
    fireEvent.mouseDown(view.getByLabelText('Loại thông báo'));
    fireEvent.click(await view.findByText('Tùy chỉnh', { selector: '.ant-select-item-option-content' }));
    fireEvent.change(view.getByLabelText('Tên loại thông báo'), { target: { value: 'Lịch thi đấu' } });
    if (role === 'isAdmin') {
        fireEvent.mouseDown(view.getByLabelText('Vai trò'));
        fireEvent.click(await view.findByText('Khách hàng', { selector: '.ant-select-item-option-content' }));
    }
    fireEvent.change(view.getByLabelText('Tiêu đề'), { target: { value: 'Thông báo mới' } });
    fireEvent.change(view.getByLabelText('Nội dung'), { target: { value: 'Nội dung thử nghiệm' } });
    fireEvent.click(view.getByRole('button', { name: 'Gửi thông báo' }));
    await waitFor(() => expect(api.send).toHaveBeenCalledWith({
        title: 'Thông báo mới', content: 'Nội dung thử nghiệm', type: 'CUSTOM_NOTI',
        customTypeName: 'Lịch thi đấu', roles: ['isClient'],
    }));
});

afterEach(() => { localStorage.removeItem('user'); jest.clearAllMocks(); });
