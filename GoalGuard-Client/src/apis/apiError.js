import { loginPathForCourt } from '../utils/courtNavigation';
import { notification } from 'antd';
import axios from 'axios';

const handled = new WeakSet();
const businessFields = {
    EMAIL_EXISTED: 'email',
    PHONE_EXISTED: 'phone',
    INCORRECT_OLD_PASSWORD: 'currentPassword',
    COURT_EXISTED: 'name',
    CATALOG_EXISTED: 'name',
    PRODUCT_EXISTED: 'name',
};
const aliases = {
    username: 'name', phone: 'phoneNo', newPassword: 'password',
    areaId: 'id_areas', fieldTypeId: 'id_field_types', productTypeId: 'id_product_type',
    name: 'type', imageQr: 'image2',
};

function violations(body) {
    const errors = body?.result?.errors;
    if (Array.isArray(errors) && errors.length) return errors;
    const field = businessFields[body?.code];
    return field ? [{ field, message: body.message }] : [];
}

function applyErrors(form, errors) {
    const names = new Set(Object.keys(form?.getFieldsValue() || {}));
    const fields = new Map();
    const other = new Set();
    errors.forEach(({ field, message, reason }) => {
        const text = message || reason || 'Dữ liệu không hợp lệ';
        const snake = field?.replace(/[A-Z]/g, letter => '_' + letter.toLowerCase());
        const name = [field, snake, aliases[field]].find(key => names.has(key));
        if (!name) {
            other.add(text);
            return;
        }
        if (!fields.has(name)) fields.set(name, new Set());
        fields.get(name).add(text);
    });
    if (fields.size) {
        form.setFields(Array.from(fields, ([name, messages]) => ({ name, errors: [...messages] })));
    }
    return [...other];
}

// Form submissions handle field errors in their catch block.
export function interceptApiError(error) {
    const body = error.response?.data;
    if (body?.code === 'COURT_HAS_BOOKINGS') return;
    if (error.config?.method !== 'get' && violations(body).length) return;
    handleApiError(error);
}

export function handleApiError(error, form) {
    if (axios.isCancel(error) || handled.has(error)) return;
    if (error && typeof error === 'object') handled.add(error);
    const response = error?.response;
    const body = response?.data;
    const token = error?.config?.headers?.Authorization;
    if (response?.status === 401 && body?.code === 'UNAUTHENTICATED' && token) {
        if (token !== localStorage.getItem('token')) return;
        localStorage.removeItem('token');
        localStorage.removeItem('user');
        if (window.location.pathname !== '/login') window.location.replace(loginPathForCourt(window.location.pathname));
        return;
    }
    if ((!response && error?.isAxiosError) || (!body?.code && [502, 503, 504].includes(response?.status))) {
        notification.error({
            key: 'api-unavailable',
            message: 'Không thể kết nối đến máy chủ',
            description: 'Vui lòng kiểm tra kết nối mạng và thử lại sau.',
        });
        return;
    }
    const errors = violations(body);
    const other = applyErrors(form, errors);
    if (errors.length && !other.length) return;
    notification.error({
        message: body?.message || 'Không thể thực hiện yêu cầu. Vui lòng thử lại.',
        description: other.join(' ') || undefined,
    });
}
