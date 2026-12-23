import React from 'react';
import { fireEvent, render, screen } from '@testing-library/react';
import { Form, Input, notification } from 'antd';
import axiosClient from './axiosClient';
import { handleApiError } from './apiError';

test('Axios validation reaches the Ant Design field and retains the submitted value', async () => {
    const original = window.matchMedia;
    window.matchMedia = () => ({
        matches: false, addListener() {}, removeListener() {},
        addEventListener() {}, removeEventListener() {},
    });
    const toast = jest.spyOn(notification, 'error').mockImplementation(() => {});
    const adapter = jest.fn(config => Promise.reject({
        config,
        response: {
            status: 400,
            data: {
                code: 'INVALID_INPUT',
                result: { errors: [{ field: 'newPassword', message: 'Mật khẩu chưa hợp lệ' }] },
            },
        },
    }));

    function PasswordForm() {
        const [form] = Form.useForm();
        const submit = async values => {
            try {
                await axiosClient.put('/user/changePassword/1', { newPassword: values.password }, { adapter });
            } catch (error) {
                handleApiError(error, form);
            }
        };
        return (
            <Form form={form} onFinish={submit}>
                <Form.Item name="password"><Input aria-label="Password" /></Form.Item>
                <button type="submit">Save</button>
            </Form>
        );
    }

    localStorage.setItem('token', 'test-token');
    const view = render(<PasswordForm />);
    try {
        const input = screen.getByLabelText('Password');
        fireEvent.change(input, { target: { value: 'example' } });
        fireEvent.click(screen.getByText('Save'));
        await screen.findByText('Mật khẩu chưa hợp lệ');
        expect(input.value).toBe('example');
        expect(adapter.mock.calls[0][0].headers.Authorization).toBe('test-token');
        expect(toast).not.toHaveBeenCalled();
    } finally {
        view.unmount();
        localStorage.removeItem('token');
        toast.mockRestore();
        window.matchMedia = original;
    }
});
