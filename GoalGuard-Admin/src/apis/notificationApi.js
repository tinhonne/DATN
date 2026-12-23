import axiosClient from './axiosClient';

const base = '/notifications/me';
const notificationApi = {
    search: email => axiosClient.get('/notifications/recipients', { params: { email } }),
    sent: params => axiosClient.get('/notifications/sent', { params }),
    sentEmailSuggestions: email => axiosClient.get('/notifications/sent/recipient-emails', { params: { email } }),
    sentRecipients: (id, params) => axiosClient.get('/notifications/sent/' + id + '/recipients', { params }),
    send: data => axiosClient.post('/notifications', data),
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
