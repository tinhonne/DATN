import React, { useEffect, useRef, useState } from 'react';
import { AutoComplete, Button, Card, DatePicker, Form, Input, Modal, Pagination, Radio, Select, Spin, Table, Tag, notification } from 'antd';
import { PlusOutlined, SearchOutlined } from '@ant-design/icons';
import viVN from 'antd/lib/date-picker/locale/vi_VN';
import 'dayjs/locale/vi';
import api from '../../../apis/notificationApi';
import { handleApiError } from '../../../apis/apiError';
import './sentNotifications.css';

const roles = { isClient: 'Khách hàng', isSeller: 'Chủ sân', isAdmin: 'Admin' };
const types = { SYSTEM: 'Hệ thống', TOURNAMENT: 'Giải đấu', PROMOTION: 'Khuyến mãi', CUSTOM_NOTI: 'Tùy chỉnh' };
const typeColors = { SYSTEM: 'blue', TOURNAMENT: 'green', PROMOTION: 'gold', CUSTOM_NOTI: 'purple' };
const options = labels => Object.entries(labels).map(([value, label]) => ({ value, label }));

const defaultListFilters = { page: 0, size: 10, sort: 'NEWEST' };
const forAccounts = row => !row.role && row.recipientCount > 0;
const audienceOptions = [
    { value: 'ACCOUNT', label: 'Theo tài khoản' },
    { value: 'ROLE', label: 'Theo vai trò' },
    { value: 'CLIENT', label: roles.isClient },
    { value: 'SELLER', label: roles.isSeller },
    { value: 'ADMIN', label: roles.isAdmin },
];

function SentKeywordInput({ id, value, onChange }) {
    const [query, setQuery] = useState('');
    const [suggestions, setSuggestions] = useState([]);
    useEffect(() => {
        const term = query.trim();
        if (term.length < 2 || term.length > 255) return;
        let active = true;
        const timer = setTimeout(async () => {
            try {
                const users = await api.sentEmailSuggestions(term);
                if (active) setSuggestions([...new Set(users.map(user => user.email))]
                    .map(email => ({ value: email })));
            } catch {
                if (active) setSuggestions([]);
            }
        }, 300);
        return () => { active = false; clearTimeout(timer); };
    }, [query]);

    function updateQuery(text) {
        setSuggestions([]);
        setQuery(text);
    }

    return <AutoComplete id={id} value={value ?? ''} onChange={onChange}
        options={suggestions} filterOption={false} allowClear
        onSearch={updateQuery} onSelect={() => updateQuery('')}
        onBlur={() => updateQuery('')} onClear={() => updateQuery('')}
        style={{ width: '100%' }}>
        <Input maxLength={255} prefix={<SearchOutlined />} placeholder="Nhập tiêu đề, nội dung hoặc email" />
    </AutoComplete>;
}

function SentRecipients({ id, count }) {
    const [page, setPage] = useState(1);
    const [data, setData] = useState({ items: [], total: count });
    const [loading, setLoading] = useState(true);
    const [failed, setFailed] = useState(false);
    const [retry, setRetry] = useState(0);
    useEffect(() => {
        let active = true;
        setLoading(true);
        setFailed(false);
        api.sentRecipients(id, { page: page - 1, size: 10 })
            .then(result => { if (active) setData(result); })
            .catch(() => { if (active) setFailed(true); })
            .finally(() => { if (active) setLoading(false); });
        return () => { active = false; };
    }, [id, page, retry]);
    return <div className="sent-notice-recipients">
        <div className="sent-notice-detail-label">Người nhận ({data.total})</div>
        {failed ? <div>Không tải được danh sách người nhận. <Button type="link" onClick={() => setRetry(r => r + 1)}>Thử lại</Button></div>
            : <Spin spinning={loading}>
                <ul className="sent-notice-recipient-list">
                    {data.items.map(user => <li key={user.id}>
                        <strong>{user.username || 'Chưa cập nhật tên'}</strong>
                        <span>{user.email}</span>
                    </li>)}
                </ul>
                {!loading && !data.items.length && <div>Không có người nhận.</div>}
                <Pagination size="small" current={page} pageSize={10} total={data.total} hideOnSinglePage
                    showSizeChanger={false} onChange={setPage} disabled={loading} />
            </Spin>}
    </div>;
}

export default function NotificationManagement() {
    const seller = JSON.parse(localStorage.getItem('user') || '{}')?.role === 'isSeller';
    const [form] = Form.useForm();
    const [filterForm] = Form.useForm();
    const [rows, setRows] = useState([]);
    const [total, setTotal] = useState(0);
    const [filters, setFilters] = useState(defaultListFilters);
    const [expandedKeys, setExpandedKeys] = useState([]);
    const [open, setOpen] = useState(false);
    const [mode, setMode] = useState('roles');
    const [saving, setSaving] = useState(false);
    const [loading, setLoading] = useState(false);
    const [query, setQuery] = useState('');
    const [matches, setMatches] = useState([]);
    const [searching, setSearching] = useState(false);
    const busy = useRef(false);

    useEffect(() => {
        let active = true;
        setLoading(true);
        api.sent(filters).then(result => {
            if (active) {
                setRows(result.items);
                setTotal(result.total);
            }
        }).catch(error => {
            if (active) { setRows([]); setTotal(0); handleApiError(error); }
        }).finally(() => { if (active) setLoading(false); });
        return () => { active = false; };
    }, [filters]);

    function applyFilters({ keyword, type, audience, dates, sort }) {
        setExpandedKeys([]);
        setFilters(previous => ({
            page: 0, size: previous.size, keyword: keyword?.trim() || undefined,
            type, audience, sort,
            fromDate: dates?.[0]?.format('YYYY-MM-DD'), toDate: dates?.[1]?.format('YYYY-MM-DD'),
        }));
    }

    function resetFilters() {
        filterForm.resetFields();
        setExpandedKeys([]);
        setFilters({ ...defaultListFilters });
    }
    useEffect(() => {
        const email = query.trim();
        setMatches([]);
        if (!open || mode !== 'users' || email.length < 2) {
            setSearching(false);
            return;
        }
        let active = true;
        setSearching(true);
        const timer = setTimeout(async () => {
            try {
                const found = await api.search(email);
                if (active) setMatches(found.map(u => ({ value: u.id, label: u.email })));
            } catch (error) { if (active) handleApiError(error); }
            finally { if (active) setSearching(false); }
        }, 300);
        return () => { active = false; clearTimeout(timer); };
    }, [open, mode, query]);

    function close() {
        setOpen(false);
        setQuery('');
        setMode('roles');
        form.resetFields();
    }

    async function submit({ title, content, type, roles: selected, userIds, customTypeName }) {
        if (busy.current) return;
        busy.current = true;
        setSaving(true);
        try {
            const audience = mode === 'users' ? { userIds } : { roles: seller ? ['isClient'] : selected };
            const result = await api.send({ title: title.trim(), content: content.trim(), type, ...audience,
                ...(type === 'CUSTOM_NOTI' ? { customTypeName: customTypeName.trim() } : {}) });
            notification.success({ message: 'Đã gửi đến ' + result.recipientCount + ' tài khoản' });
            close();
            window.dispatchEvent(new Event('goalguard:inbox-changed'));
            setExpandedKeys([]);
            setFilters(previous => ({ ...previous, page: 0 }));
        } catch (error) { handleApiError(error, form); }
        finally { busy.current = false; setSaving(false); }
    }

    const columns = [
        { title: 'Tiêu đề', dataIndex: 'title', width: '30%',
            render: value => <span className="sent-notice-title">{value}</span> },
        { title: 'Loại', dataIndex: 'type',
            render: (value, row) => <Tag color={typeColors[value]} style={{ whiteSpace: 'normal', overflowWrap: 'anywhere' }}>{(value === 'CUSTOM_NOTI' && row.customTypeName) || types[value] || value}</Tag> },
        { title: 'Đối tượng', dataIndex: 'role', render: (role, row) =>
            role ? role.split(',').map(r => <Tag key={r}>{roles[r] || r}</Tag>) : row.recipientCount ? 'Theo tài khoản' : '—' },
        { title: 'Số người nhận', dataIndex: 'recipientCount', align: 'right' },
        { title: 'Ngày gửi', dataIndex: 'createdAt', render: date => date ? new Date(date).toLocaleString('vi-VN') : '—' },
    ];
    const required = message => [{ required: true, whitespace: true, message }];
    return <Card style={{ margin: '28px 20px' }} title="Thông báo đã gửi"
        extra={<Button type="primary" icon={<PlusOutlined />} onClick={() => setOpen(true)}>Tạo thông báo</Button>}>
        <Form form={filterForm} name="sentNoticeFilters" layout="vertical" className="sent-notice-filters"
            initialValues={{ sort: 'NEWEST' }} onFinish={applyFilters}>
            <Form.Item name="keyword" label="Từ khóa" className="sent-notice-filter-keyword"
                extra="Email phải khớp đầy đủ hoặc chọn từ gợi ý.">
                <SentKeywordInput />
            </Form.Item>
            <Form.Item name="type" label="Loại">
                <Select allowClear placeholder="Tất cả loại" options={options(types)} />
            </Form.Item>
            <Form.Item name="audience" label="Đối tượng">
                <Select allowClear placeholder="Tất cả đối tượng" options={audienceOptions.filter(option =>
                    !seller || !['SELLER', 'ADMIN'].includes(option.value))} />
            </Form.Item>
            <Form.Item name="dates" label="Khoảng ngày gửi" className="sent-notice-filter-dates">
                <DatePicker.RangePicker locale={viVN} format="DD/MM/YYYY" allowEmpty={[true, true]}
                    placeholder={['Từ ngày', 'Đến ngày']} />
            </Form.Item>
            <Form.Item name="sort" label="Sắp xếp ngày gửi">
                <Select options={[{ value: 'NEWEST', label: 'Mới nhất' }, { value: 'OLDEST', label: 'Cũ nhất' }]} />
            </Form.Item>
            <div className="sent-notice-filter-actions">
                <Button type="primary" htmlType="submit" icon={<SearchOutlined />} aria-label="Tìm kiếm">Tìm kiếm</Button>
                <Button onClick={resetFilters}>Đặt lại</Button>
            </div>
        </Form>
        <Table className="sent-notice-table" rowKey="id" scroll={{ x: 780 }} loading={loading} dataSource={rows} columns={columns}
            pagination={{ current: filters.page + 1, pageSize: filters.size, total,
                showSizeChanger: true, pageSizeOptions: [10, 20, 50],
                showTotal: count => 'Tổng ' + count + ' thông báo',
                onChange: (page, size) => {
                    setExpandedKeys([]);
                    setFilters(previous => ({ ...previous, page: size === previous.size ? page - 1 : 0, size }));
                },
            }}
            rowClassName={(row, index) => expandedKeys.includes(row.id)
                ? 'sent-notice-row sent-notice-row-open'
                : 'sent-notice-row' + (index % 2 ? ' sent-notice-row-alt' : '')}
            onRow={row => ({
                tabIndex: 0,
                'aria-expanded': expandedKeys.includes(row.id),
                onKeyDown: event => {
                    if (event.key === 'Enter' || event.key === ' ') {
                        event.preventDefault();
                        if (!event.repeat) event.currentTarget.click();
                    }
                },
            })}
            expandable={{
                showExpandColumn: false,
                expandRowByClick: true,
                expandedRowKeys: expandedKeys,
                onExpand: (expanded, row) => setExpandedKeys(expanded ? [row.id] : []),
                expandedRowRender: row => <section className="sent-notice-detail">
                    <div className="sent-notice-detail-label">Nội dung thông báo</div>
                    <div className="sent-notice-detail-content">{row.content}</div>
                    {forAccounts(row) && expandedKeys.includes(row.id) &&
                        <SentRecipients key={row.id} id={row.id} count={row.recipientCount} />}
                </section>,
            }} />
        <Modal title="Tạo thông báo" open={open} onCancel={close} onOk={() => form.submit()}
            okText="Gửi thông báo" cancelText="Hủy" confirmLoading={saving} closable={!saving}
            maskClosable={!saving} keyboard={!saving} cancelButtonProps={{ disabled: saving }}>
            <Form layout="vertical" form={form} onFinish={submit} initialValues={{ type: seller ? 'TOURNAMENT' : 'SYSTEM' }}>
                <Form.Item label="Loại thông báo" name="type">
                    <Select options={options(types).filter(t => !seller || t.value !== 'SYSTEM')} />
                </Form.Item>
                <Form.Item noStyle shouldUpdate={(previous, current) => previous.type !== current.type}>
                    {({ getFieldValue }) => getFieldValue('type') === 'CUSTOM_NOTI' && (
                        <Form.Item name="customTypeName" label="Tên loại thông báo" preserve={false}
                            rules={[...required('Nhập tên loại thông báo'), { max: 100, message: 'Tối đa 100 ký tự' }]}>
                            <Input maxLength={100} placeholder="VD: Bảo trì hệ thống, Lịch thi đấu" />
                        </Form.Item>
                    )}
                </Form.Item>
                <Form.Item label="Gửi đến" extra={seller ? 'Chỉ khách từng đặt sân hoặc dịch vụ của bạn.' : null}>
                    <Radio.Group value={mode} onChange={e => { setMode(e.target.value); setQuery(''); }}>
                        <Radio.Button value="roles">{seller ? 'Tất cả khách của tôi' : 'Theo vai trò'}</Radio.Button>
                        <Radio.Button value="users">Chọn theo email</Radio.Button>
                    </Radio.Group>
                </Form.Item>
                {mode === 'roles' && !seller && <Form.Item name="roles" label="Vai trò"
                    rules={[{ required: true, type: 'array', min: 1, message: 'Chọn ít nhất một vai trò' }]}>
                    <Select mode="multiple" allowClear placeholder="Chọn một hoặc nhiều vai trò" options={options(roles)} />
                </Form.Item>}
                {mode === 'users' && <Form.Item name="userIds" label="Tài khoản nhận"
                    rules={[{ required: true, type: 'array', min: 1, message: 'Chọn ít nhất một tài khoản' }]}>
                    <Select mode="multiple" showSearch allowClear filterOption={false} options={matches}
                        placeholder="Nhập ít nhất 2 ký tự của email" loading={searching}
                        onSearch={setQuery} onSelect={() => setQuery('')} onClear={() => setQuery('')}
                        notFoundContent={searching ? 'Đang tìm…' : query.trim().length < 2 ? 'Nhập ít nhất 2 ký tự' : 'Không có tài khoản phù hợp'} />
                </Form.Item>}
                <Form.Item name="title" label="Tiêu đề" rules={required('Nhập tiêu đề')}><Input maxLength={255} /></Form.Item>
                <Form.Item name="content" label="Nội dung" rules={required('Nhập nội dung')}><Input.TextArea rows={4} maxLength={10000} /></Form.Item>
            </Form>
        </Modal>
    </Card>;
}
