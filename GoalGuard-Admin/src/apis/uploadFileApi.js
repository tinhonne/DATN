import { notification } from "antd";
import { ref, uploadBytesResumable, getDownloadURL } from "firebase/storage";
import { storage, useLocalStorageEmulator } from "../config/FirebaseConfig";

import { isValidImage, UPLOAD_TIMEOUT_MS } from '../utils/imageUpload';

const uploadFileApi = {
  async uploadFile(file) {
    let task;
    let timer;
    let expired = false;
    const deadline = new Promise((_, reject) => {
      timer = setTimeout(() => {
        expired = true;
        reject(new Error('Upload timed out'));
        task?.cancel();
      }, UPLOAD_TIMEOUT_MS);
    });

    try {
      // One deadline covers validation, the transfer and the download URL.
      if (!await Promise.race([isValidImage(file), deadline])) {
        notification.error({
          message: "Ảnh không hợp lệ",
          description: "Vui lòng chọn ảnh JPG, JPEG, PNG, GIF hoặc WebP có nội dung khớp với đuôi tệp.",
        });
        return null;
      }
      const target = ref(storage, Date.now() + file.name);
      task = uploadBytesResumable(target, file);
      const snapshot = await Promise.race([task, deadline]);
      return await Promise.race([getDownloadURL(snapshot.ref), deadline]);
    } catch (error) {
      const timeout = expired || error.code === "storage/retry-limit-exceeded";
      const retry = useLocalStorageEmulator
        ? "Kiểm tra Firebase Storage Emulator tại 127.0.0.1:9199 rồi thử lại."
        : "Kiểm tra kết nối mạng rồi thử lại.";
      notification.error({
        message: timeout ? "Tải ảnh quá thời gian cho phép (30 giây)" : "Không thể tải ảnh lên",
        description: timeout ? retry : "Vui lòng chọn lại tệp ảnh và thử lại. (" + (error.code || "storage/unknown") + ")",
      });
      return null;
    } finally {
      clearTimeout(timer);
    }
  },
};

export default uploadFileApi;
