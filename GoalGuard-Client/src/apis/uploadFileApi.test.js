import { notification } from 'antd';
import axiosClient from './axiosClient';
import { handleApiError } from './apiError';
import { isValidImage } from '../utils/imageUpload';
import uploadFileApi from './uploadFileApi';

jest.mock('./axiosClient', () => ({ post: jest.fn() }));
jest.mock('./apiError', () => ({ handleApiError: jest.fn() }));
jest.mock('../utils/imageUpload', () => ({ isValidImage: jest.fn() }));
jest.mock('antd', () => ({ notification: { error: jest.fn() } }));

const file = new File(['image'], 'court.png', { type: 'image/png' });
beforeEach(() => {
    jest.clearAllMocks();
    isValidImage.mockResolvedValue(true);
});

test('uploads a multipart file through the authenticated Axios client and returns the backend URL', async () => {
    axiosClient.post.mockResolvedValue({ url: 'http://127.0.0.1:9199/image' });
    await expect(uploadFileApi.uploadFile(file)).resolves.toBe('http://127.0.0.1:9199/image');
    expect(axiosClient.post).toHaveBeenCalledTimes(1);
    const [path, data, config] = axiosClient.post.mock.calls[0];
    expect(path).toBe('/upload/image');
    expect(data).toBeInstanceOf(FormData);
    expect(data.get('file')).toBe(file);
    expect(config.headers['Content-Type']).toBe('multipart/form-data');
    expect(config.timeout).toBeUndefined();
});

test('does not upload an invalid image', async () => {
    isValidImage.mockResolvedValue(false);
    await expect(uploadFileApi.uploadFile(file)).resolves.toBeNull();
    expect(axiosClient.post).not.toHaveBeenCalled();
    expect(notification.error).toHaveBeenCalledTimes(1);
});

test.each([
    [400, 'UPLOAD_INVALID_IMAGE'],
    [401, 'UNAUTHENTICATED'],
    [413, 'UPLOAD_FILE_TOO_LARGE'],
    [502, 'UPLOAD_STORAGE_UNAVAILABLE'],
    [504, 'UPLOAD_TIMEOUT'],
])('handles backend error %i %s without returning an image URL', async (status, code) => {
    const error = { response: { status, data: { code, message: code } } };
    axiosClient.post.mockRejectedValue(error);
    await expect(uploadFileApi.uploadFile(file)).resolves.toBeNull();
    expect(handleApiError).toHaveBeenCalledWith(error);
});

test('does not return an undefined URL on a malformed response', async () => {
    axiosClient.post.mockResolvedValue({});
    await expect(uploadFileApi.uploadFile(file)).resolves.toBeNull();
    expect(handleApiError).toHaveBeenCalledTimes(1);
});
