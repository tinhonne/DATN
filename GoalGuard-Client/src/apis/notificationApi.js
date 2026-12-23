import axiosClient from './axiosClient';

const base = '/notifications/me';
const notificationApi = {
    list: params => axiosClient.get(base, { params }),
    count: async () => {
        const result = await axiosClient.get(base + '/unread-count');
        return typeof result === 'number' ? result : result.data;
    },
    detail: id => axiosClient.get(base + '/' + id),
    read: id => axiosClient.patch(base + '/' + id + '/read'),
    readAll: () => axiosClient.patch(base + '/read-all'),
};
export default notificationApi;
