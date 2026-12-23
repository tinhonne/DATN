import { interceptApiError } from './apiError';
import axios from 'axios';
import queryString from 'query-string';
import { createBrowserHistory } from "history";

export const history = createBrowserHistory();

const axiosClient = axios.create({
    baseURL: process.env.REACT_APP_API_URL,
    headers: {
        'content-type': 'application/json'
    },
    paramsSerializer: params => queryString.stringify(params),
});

axiosClient.interceptors.request.use(async (config) => {
    const token = localStorage.getItem('token');
    if (token) config.headers.Authorization = token;
    return config;
});

axiosClient.interceptors.response.use((response) => {
    const body = response.data;
    if (body?.code === 'SUCCESS' && Object.prototype.hasOwnProperty.call(body, 'result')) {
        return body.result;
    }
    // Reject a malformed response instead of silently passing undefined to a page.
    const error = new Error(body?.message || 'Invalid API response');
    error.config = response.config;
    error.response = response;
    interceptApiError(error);
    return Promise.reject(error);
}, (error) => {
    interceptApiError(error);
    return Promise.reject(error);
});

export default axiosClient;
