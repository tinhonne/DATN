import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Badge, Button, Modal, Pagination, Popover, Select, Spin } from 'antd';
import { BellOutlined } from '@ant-design/icons';
import { Link } from 'react-router-dom';
import api from '../apis/notificationApi';
import './notifications.css';

const inbox = '/my-notifications';
const links = { BOOKING: ['/order-list', 'Xem lịch đặt sân'], ORDER: ['/service-order-list', 'Xem đơn dịch vụ'],
    COURT: ['/asset-management', 'Quản lý sân'], TOURNAMENT: ['/tournament', 'Quản lý giải đấu'] };
const types = {
    BOOKING_CREATED: 'Lịch mới', BOOKING_CONFIRMED: 'Xác nhận lịch', BOOKING_REJECTED: 'Từ chối lịch',
    BOOKING_CANCELLED: 'Hủy lịch', BOOKING_REMINDER: 'Nhắc lịch', PAYMENT_SUCCESS: 'Thanh toán',
    ORDER_CREATED: 'Đơn dịch vụ mới', ORDER_STATUS_CHANGED: 'Trạng thái đơn',
    COURT_PENDING_APPROVAL: 'Sân chờ duyệt', COURT_APPROVED: 'Duyệt sân', COURT_REJECTED: 'Sân chưa được duyệt',
    TOURNAMENT: 'Giải đấu', PROMOTION: 'Khuyến mãi', SYSTEM: 'Hệ thống',
    BOOKING_CANCELLED_BY_CUSTOMER: 'Khách hàng hủy lịch',
    PAYMENT_FAILED: 'Thanh toán thất bại', REFUND_SUCCESS: 'Hoàn tiền thành công',
    COURT_SUSPENDED: 'Sân tạm ngừng', REVIEW_CREATED: 'Đánh giá mới',
    TOURNAMENT_PENDING_APPROVAL: 'Giải đấu chờ duyệt', CUSTOM_NOTI: 'Tùy chỉnh',
};
const typeLabel = item => (item.type === 'CUSTOM_NOTI' && item.customTypeName) || types[item.type] || item.type;
const changed = 'goalguard:inbox-changed';
const refresh = () => window.dispatchEvent(new Event(changed));
const date = value => new Date(value).toLocaleString('vi-VN', {
    hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit', year: 'numeric',
});

function Detail({ detail, setDetail }) {
    const link = detail && links[detail.referenceType];
    return (
        <Modal open={!!detail} title={detail?.title} onCancel={() => setDetail(null)} footer={null}>
            {detail && <><small>{typeLabel(detail)} · {date(detail.createdAt)}</small>
                <p style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere', marginTop: 16 }}>{detail.content}</p>
                {link && <Link to={link[0]} onClick={() => { setDetail(null); }}>{link[1]}</Link>}
            </>}
        </Modal>
    );
}

function Inbox({ compact, close, showDetail }) {
    const [page, setPage] = useState(1);
    const [state, setState] = useState('all');
    const [type, setType] = useState('');
    const [data, setData] = useState({ items: [], total: 0 });
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);
    const [saving, setSaving] = useState(false);
    const [revision, reload] = React.useReducer(n => n + 1, 0);
    const selected = useRef(0);
    const size = compact ? 5 : 20;

    useEffect(() => {
        window.addEventListener(changed, reload);
        return () => window.removeEventListener(changed, reload);
    }, []);
    useEffect(() => {
        let active = true;
        setLoading(true);
        setFailed(false);
        api.list({ page: page - 1, size, read: state === 'all' ? undefined : state === 'read', type: type || undefined })
            .then(result => {
                if (!active) return;
                if (!result.items.length && page > 1) setPage(Math.max(1, Math.ceil(result.total / size)));
                setData(result);
            }).catch(() => { if (active) setFailed(true); })
            .finally(() => { if (active) setLoading(false); });
        return () => { active = false; };
    }, [page, size, state, type, revision]);

    async function open(id) {
        const current = ++selected.current;
        try {
            const item = await api.detail(id);
            if (selected.current !== current) return;
            showDetail(item);
            if (!item.readAt) {
                await api.read(id);
                refresh();
            }
        } catch { /* Axios displays the server message. */ }
    }

    async function markAll() {
        setSaving(true);
        try {
            await api.readAll();
            setPage(1);
            refresh();
        } catch { /* Axios displays the server message. */ }
        finally { setSaving(false); }
    }

    return <div className={compact ? 'gg-inbox gg-preview' : 'gg-inbox gg-page'}>
        <div className="gg-tools">
            <strong>Thông báo</strong>
            <Button type="link" size="small" loading={saving} disabled={!data.unreadCount} onClick={markAll}>
                Đánh dấu tất cả đã đọc
            </Button>
        </div>
        {!compact && <div className="gg-filters">
            <Select aria-label="Trạng thái đọc" value={state} onChange={v => { setState(v); setPage(1); }}
                options={[{ value: 'all', label: 'Tất cả' }, { value: 'unread', label: 'Chưa đọc' }, { value: 'read', label: 'Đã đọc' }]} />
            <Select aria-label="Loại thông báo" value={type} onChange={v => { setType(v); setPage(1); }}
                options={[{ value: '', label: 'Tất cả loại thông báo' }, ...Object.entries(types).map(([value,label]) => ({ value,label }))]} />
        </div>}
        <Spin spinning={loading}>
            <div className="gg-rows">
                {failed ? <Button onClick={reload}>Thử tải lại</Button> : data.items.map(item =>
                    <button key={item.id} className={'gg-notice' + (item.readAt ? '' : ' gg-unread')} onClick={() => open(item.id)}>
                        <span className="gg-subject">{item.title}</span>
                        <span className="gg-summary">{item.summary}</span>
                        <small>{typeLabel(item)} · {date(item.createdAt)}</small>
                    </button>)}
                {!failed && !loading && !data.items.length && <p>Không có thông báo</p>}
            </div>
        </Spin>
        {compact && data.total > size && <Link className="gg-more" to={inbox} onClick={close}>Xem thêm</Link>}
        {!compact && <Pagination current={page} total={data.total} pageSize={size} onChange={setPage}
            hideOnSinglePage showSizeChanger={false} />}

    </div>;
}

export function NotificationPage() {
    const [detail, setDetail] = useState(null);
    return <>
        <Inbox compact={false} showDetail={setDetail} />
        <Detail detail={detail} setDetail={setDetail} />
    </>;
}

export function NotificationBell() {
    const [detail, setDetail] = useState(null);
    const [count, setCount] = useState(0);
    const [visible, setVisible] = useState(false);
    const token = localStorage.getItem('token');
    const update = useCallback(async () => {
        if (!token || document.hidden) return;
        try {
            const number = await api.count();
            if (localStorage.getItem('token') === token) setCount(number);
        } catch { /* Keep the last successful count. */ }
    }, [token]);
    useEffect(() => {
        if (!token) return;
        update();
        const timer = setInterval(update, 30000);
        document.addEventListener('visibilitychange', update);
        window.addEventListener(changed, update);
        return () => {
            clearInterval(timer);
            document.removeEventListener('visibilitychange', update);
            window.removeEventListener(changed, update);
        };
    }, [token, update]);
    if (!token) return null;
    return <>
    <Popover trigger="click" placement="bottomRight" open={visible}
        onOpenChange={v => { setVisible(v); if (v) update(); }}
        content={<div>{visible && <Inbox compact close={() => setVisible(false)}
            showDetail={item => { setVisible(false); setDetail(item); }} />}</div>}>
        <Badge className="gg-notification-trigger" count={count} offset={[-5, 5]}><Button className="gg-notification-button" aria-label="Thông báo" type="text" icon={<BellOutlined />} /></Badge>
    </Popover>
    <Detail detail={detail} setDetail={setDetail} />
    </>;
}
