import React from 'react';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import axiosClient from '../../apis/axiosClient';
import DashBoard from './dashBoard';

jest.mock('../../apis/axiosClient', () => ({ get: jest.fn() }));

function renderDashboard(role) {
    window.matchMedia = () => ({
        matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {},
    });
    axiosClient.get.mockReset().mockImplementation(async url => {
        if (url === '/user/profile') return { user: { id: 5, role } };
        if (url === '/statistics/5') return { courts: [{}, {}], products: [], tournaments: [], bookings: [] };
        if (url === 'dashboard/statistics') return { userCount: 123 };
        return [];
    });
    return render(<DashBoard />);
}

const urls = () => axiosClient.get.mock.calls.map(([url]) => url);

test('seller loads only their statistics and refreshes only revenue when changing dates', async () => {
    const { container } = renderDashboard('isSeller');
    await screen.findByText('Số sân');
    await waitFor(() => expect(container.querySelector('.number_total').textContent).toBe('2'));
    expect(urls().sort()).toEqual([
        expect.stringMatching(/^\/booking\/revenue-report.*&user_id=5$/),
        '/statistics/5',
        '/user/profile',
    ]);
    fireEvent.change(container.querySelector('input[type=date]'), { target: { value: '2024-02-01' } });
    await waitFor(() => expect(urls()).toHaveLength(4));
    expect(urls()[3]).toMatch(/start_date=2024-02-01.*&user_id=5$/);
});

test('admin loads the system user count and global revenue', async () => {
    renderDashboard('isAdmin');
    await screen.findByText('123');
    expect(urls()).toContain('dashboard/statistics');
    expect(urls()).not.toContain('/statistics/5');
    const report = urls().find(url => url.startsWith('/booking/revenue-report'));
    expect(report).toBeDefined();
    expect(report).not.toContain('user_id=');
});
