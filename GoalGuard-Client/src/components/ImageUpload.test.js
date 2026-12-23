import React from 'react';
import { fireEvent, render, waitFor } from '@testing-library/react';
import { notification } from 'antd';
import ImageUpload from './ImageUpload';
import axiosClient from '../apis/axiosClient';
import { handleApiError } from '../apis/apiError';

jest.mock('../apis/axiosClient', () => ({ post: jest.fn() }));
jest.mock('../apis/apiError', () => ({ handleApiError: jest.fn() }));
jest.mock('antd', () => ({ notification: { error: jest.fn() } }));

const png = new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10]);
beforeEach(() => {
    jest.clearAllMocks();
    URL.createObjectURL = jest.fn(() => 'blob:test');
    URL.revokeObjectURL = jest.fn();
    Image.prototype.decode = jest.fn().mockResolvedValue(undefined);
});

function select(file) {
    const onChange = jest.fn();
    const setLoading = jest.fn();
    const { container } = render(<ImageUpload onChange={onChange} setLoading={setLoading} />);
    const input = container.querySelector('input[type=file]');
    fireEvent.change(input, { target: { files: [file] } });
    return { input, onChange, setLoading };
}

test('passes the selected File to Java and only the URL to the form', async () => {
    const file = new File([png], 'court.PNG', { type: 'image/png' });
    const url = 'http://127.0.0.1:9199/court.png';
    axiosClient.post.mockResolvedValue({ url });
    const { input, onChange, setLoading } = select(file);
    expect(input.disabled).toBe(true);
    await waitFor(() => expect(onChange).toHaveBeenCalledWith(url));
    expect(axiosClient.post.mock.calls[0][1].get('file')).toBe(file);
    expect(setLoading).toHaveBeenLastCalledWith(false);
    expect(input.disabled).toBe(false);
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:test');
});

test.each([
    ['fake.jpg', 'image/jpeg', 'not an image'],
    ['empty.png', 'image/png', ''],
    ['wrong.png', 'image/jpeg', png],
    ['wrong.jpg', 'image/jpeg', png],
    ['file.svg', 'image/svg+xml', '<svg/>'],
    ['broken.png', 'image/png', png],
    ['fake.webp', 'image/webp', 'RIFF0000WAVE'],
])('blocks %s before uploading and preserves the existing form value', async (name, type, bytes) => {
    Image.prototype.decode.mockRejectedValue(new Error('invalid image'));
    const { input, onChange, setLoading } = select(new File([bytes], name, { type }));
    await waitFor(() => expect(setLoading).toHaveBeenLastCalledWith(false));
    expect(onChange).not.toHaveBeenCalled();
    expect(axiosClient.post).not.toHaveBeenCalled();
    expect(notification.error).toHaveBeenCalledTimes(1);
    expect(input.disabled).toBe(false);
});

test('recovers from a backend timeout and preserves the previous form URL', async () => {
    const error = { response: { status: 504, data: { code: 'UPLOAD_TIMEOUT' } } };
    axiosClient.post.mockRejectedValue(error);
    const { input, onChange, setLoading } = select(new File([png], 'court.png', { type: 'image/png' }));
    await waitFor(() => expect(setLoading).toHaveBeenLastCalledWith(false));
    expect(handleApiError).toHaveBeenCalledWith(error);
    expect(onChange).not.toHaveBeenCalled();
    expect(input.disabled).toBe(false);
});
