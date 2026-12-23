import { handleApiError } from '../../apis/apiError';
import {
    FormOutlined,
    HomeOutlined
} from '@ant-design/icons';
import {
    Breadcrumb,
    Button,
    Card,
    Col,
    Divider,
    Form,
    Input,
    Modal,
    Row,
    Spin,
    notification
} from 'antd';
import React, { useEffect, useState } from 'react';
import { Select } from "antd";

import ImageUpload from '../../components/ImageUpload';
import userApi from "../../apis/userApi";

import "./profile.css";

const Profile = () => {
    const [form] = Form.useForm();
    const [loading, setLoading] = useState(true);
    const [userData, setUserData] = useState({});
    const [isVisibleModal, setVisibleModal] = useState(false);

    const loadProfile = async () => {
        try {
            const response = await userApi.getProfile();
            setUserData(response.user);
        } catch (error) {
            console.log("Failed:", error);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadProfile();
        window.scrollTo(0, 0);
    }, []);

    const handleFormSubmit = async (values) => {
        try {
            const res = await userApi.updateProfile(values, userData.id);

            if (!res) {
                notification.error({
                    message: "Thông báo",
                    description: "Cập nhật tài khoản thất bại",
                });
            } else {
                notification.success({
                    message: "Thông báo",
                    description: "Cập nhật tài khoản thành công",
                });

                setVisibleModal(false);
                await loadProfile();
            }
        } catch (err) {
            handleApiError(err, form);
        }
    };



    return (
        <div className="profile-container">

            <Spin spinning={loading}>

                {/* Breadcrumb */}
                <div className="profile-breadcrumb">
                    <Breadcrumb>
                        <Breadcrumb.Item>
                            <HomeOutlined />
                        </Breadcrumb.Item>
                        <Breadcrumb.Item>
                            <FormOutlined />
                            <span>Trang cá nhân</span>
                        </Breadcrumb.Item>
                    </Breadcrumb>
                </div>

                <Row justify="center" className="profile-card-row">

                    {/* Profile Card */}
                    <Col xs={24} sm={22} md={18} lg={14} xl={12} className="profile-card-column">
                        <Card
                            className="profile-card-ui"
                            hoverable
                        >
                            <div className="profile-header">
                                <img
                                    src={userData?.image}
                                    className="profile-avatar"
                                    alt="avatar"
                                />
                                <h2 className="profile-name">Hello {userData?.username}</h2>
                                <p className="profile-email">Email: {userData?.email}</p>
                                 <p className="profile-phone">SĐT: {userData?.phone}</p>
                                <p className="profile-age">Tuổi: {userData?.age}</p>
                                <p className="profile-gender">
                                    Giới tính: {
                                        userData?.gender === "male" ? "Nam" :
                                        userData?.gender === "female" ? "Nữ" :
                                        "Chưa có thông tin"
                                    }
                                    </p>


                                <Divider />

                                <Button
                                    className="btn-update"
                                    onClick={() => {
                                        form.setFieldsValue({
                                            username: userData.username, email: userData.email,
                                            phone: userData.phone, age: userData.age,
                                            gender: userData.gender, image: userData.image
                                        });
                                        setVisibleModal(true);
                                    }}
                                >
                                    Cập nhật hồ sơ
                                </Button>
                            </div>
                        </Card>
                    </Col>

                </Row>

                {/* Modal Update Profile */}
                <Modal
                    title="Cập nhật hồ sơ"
                    open={isVisibleModal}
                    onCancel={() => setVisibleModal(false)}
                    className="profile-modal"
                    footer={null}
                >
                    <Form
                        form={form}
                        initialValues={{
                            username: userData?.username,
                            email: userData?.email,
                            phone: userData?.phone,
                            age: userData?.age,
                            gender: userData?.gender,
                            image: userData?.image
                        }}
                        onFinish={handleFormSubmit}
                    >
                        <Spin spinning={loading}>
                            <Form.Item
                                label="Tên"
                                name="username"
                                rules={[{ required: true }]}
                            >
                                <Input />
                            </Form.Item>

                            <Form.Item
                                label="Email"
                                name="email"
                                rules={[
                                    { required: true },
                                    { type: "email", message: "Email không hợp lệ!" },
                                ]}
                            >
                                <Input />
                            </Form.Item>

                            <Form.Item
                                label="Số điện thoại"
                                name="phone"
                                rules={[
                                    { required: true },
                                    { pattern: /^[0-9]{10}$/ },
                                ]}
                            >
                                <Input />
                            </Form.Item>

<Form.Item
    label="Tuổi"
    name="age"
    rules={[
        { required: true, message: "Vui lòng nhập tuổi" },
        {
            pattern: /^[1-9][0-9]?$/,
            message: "Tuổi phải là số dương (1 - 99)",
        },
    ]}
>
    <Input type="number" min={1} max={99} />
</Form.Item>


<Form.Item
    label="Giới tính"
    name="gender"
    rules={[{ required: true, message: "Vui lòng chọn giới tính" }]}
>
    <Select placeholder="Chọn giới tính">
        <Select.Option value="male">Nam</Select.Option>
        <Select.Option value="female">Nữ</Select.Option>
        <Select.Option value="other">Khác</Select.Option>
    </Select>
</Form.Item>



                            <Form.Item label="Ảnh đại diện" name="image">
                                <ImageUpload setLoading={setLoading} />
                            </Form.Item>

                            <Button className="btn-save" htmlType="submit">
                                Lưu thay đổi
                            </Button>
                        </Spin>
                    </Form>
                </Modal>

            </Spin>

        </div>
    );
};

export default Profile;
