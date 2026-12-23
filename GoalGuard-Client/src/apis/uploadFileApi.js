import { notification } from 'antd';
import { isValidImage } from '../utils/imageUpload';
import axiosClient from './axiosClient';
import { handleApiError } from './apiError';

const uploadFileApi = {
  async uploadFile(file) {
    try {
      // Browser validation improves feedback; every file is validated again by Java.
      if (!await isValidImage(file)) {
        notification.error({
          message: "Ảnh không hợp lệ",
          description: "Vui lòng chọn ảnh JPG, JPEG, PNG, GIF hoặc WebP có nội dung khớp với đuôi tệp.",
        });
        return null;
      }
      const data = new FormData();
      data.append('file', file);
      const response = await axiosClient.post('/upload/image', data, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      if (!response?.url) throw new Error('Missing image URL');
      return response.url;
    } catch (error) {
      handleApiError(error);
      return null;
    }
  },
};

export default uploadFileApi;
