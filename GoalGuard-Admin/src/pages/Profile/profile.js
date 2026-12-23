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
    Form, Input,
    Modal,
    Row,
    Spin,
    notification
} from 'antd';
import React, { useEffect, useState } from 'react';
import ReactWeather, { useOpenWeather } from 'react-open-weather';
import ImageUpload from '../../components/ImageUpload';
import userApi from "../../apis/userApi";
import "./profile.css";


const Profile = () => {
    const [form] = Form.useForm();

    const [loading, setLoading] = useState(true);
    const [userData, setUserData] = useState([]);
    const [isVisibleModal, setVisibleModal] = useState(false);

    const { data, isLoading, errorMessage } = useOpenWeather({
        key: '03b81b9c18944e6495d890b189357388',
        lat: '16.060094749570567',
        lon: '108.2097695823264',
        lang: 'en',
        unit: 'metric',
    });
    let isMounted = true; // Biến để theo dõi trạng thái mounted/unmounted của component

    // Hàm để fetch dữ liệu và cập nhật state
    const fetchData = async () => {
        try {
            const response = await userApi.getProfile();
            if (isMounted) { // Kiểm tra component có được mounted không trước khi cập nhật state
                setUserData(response.user);
                setLoading(false);
            }
        } catch (error) {
            console.log('Failed to fetch profile user:' + error);
        }
    };

    useEffect(() => {



        // Gọi hàm fetch dữ liệu
        fetchData();

        // Cleanup function để hủy bỏ các hoạt động bất đồng bộ khi component unmounts
        return () => {
            isMounted = false; // Đặt isMounted thành false khi component unmounts
        };
    }, []);

    const handleFormSubmit = async (values) => {
        try {
            const formatData = {
                "email": values.email,
                "phone": values.phone,
                "username": values.username,
                "image": values.image,
                "image_qr": values.image2
            };
            console.log(userData);
            await userApi.updateProfile(formatData, userData.id)
                .then(response => {
                    console.log(response);
                    if (response === '' || response === undefined) {
                        notification.error({
                            message: 'Thông báo',
                            description: 'Cập nhật tài khoản thất bại',
                        });
                    } else {
                        notification.success({
                            message: 'Thông báo',
                            description: 'Cập nhật tài khoản thành công',
                        });
                        setVisibleModal(false)

                    }
                });
            await fetchData();
        } catch (error) {
            handleApiError(error, form);
        }
    };



    return (
        <div>
            <Spin spinning={loading}>
                <div style={{ marginTop: 20, marginLeft: 24 }}>
                    <Breadcrumb>
                        <Breadcrumb.Item href="">
                            <HomeOutlined />
                        </Breadcrumb.Item>
                        <Breadcrumb.Item href="">
                            <FormOutlined />
                            <span>Trang cá nhân</span>
                        </Breadcrumb.Item>
                    </Breadcrumb>
                </div>

                <div>
                    <div>
                        <Row justify="center">
                            <Col span="9" style={{ marginTop: 20, marginLeft: 20, marginRight: 20 }}>
                                <Card hoverable={true} className="profile-card" style={{ padding: 0, margin: 0 }}>
                                    <Row justify="center">
                                        <img
                                            src={userData?.image}
                                            style={{
                                                width: 150,
                                                height: 150,
                                                borderRadius: '50%',
                                            }}
                                        />
                                    </Row>
                                    <Row justify="center">
                                        <Col span="24">
                                            <Row justify="center">
                                                <strong style={{ fontSize: 18 }}>{userData?.username}</strong>
                                            </Row>
                                            <Row justify="center">
                                                <p style={{ padding: 0, margin: 0, marginBottom: 5 }}>{userData?.email}</p>
                                            </Row>
                                            <Row justify="center">
                                                <p style={{ padding: 0, margin: 0, marginBottom: 0 }}>{userData?.birthday}</p>
                                            </Row>
                                            <Row justify="center">
                                                <p style={{ padding: 0, margin: 0, marginBottom: 5 }}>{userData?.phone}</p>
                                            </Row>
                                            <Divider style={{ padding: 0, margin: 0 }} ></Divider>
                                        </Col>
                                        <Button type="primary" style={{ marginTop: 15, marginBottom: 15 }} onClick={() => {
                                            form.setFieldsValue({
                                                username: userData.username, email: userData.email,
                                                phone: userData.phone, image: userData.image, image2: userData.image_qr
                                            });
                                            setVisibleModal(true);
                                        }}>Cập nhật Profile</Button>

                                    </Row>
                                    <Row>
                                        <p style={{ padding: 0, margin: 0, marginBottom: 15 }}>Ảnh QR thanh toán</p>
                                        <img
                                            src={userData?.image_qr}
                                            style={{
                                                width: 300,
                                                height: 300,
                                                marginTop: 30,
                                            }}
                                        />
                                    </Row>
                                </Card>


                            </Col>


                            <Col span="6" style={{ marginTop: 20 }}>
                                <ReactWeather
                                    isLoading={isLoading}
                                    errorMessage={errorMessage}
                                    data={data}
                                    lang="en"
                                    locationLabel="Đà Nẵng"
                                    unitsLabels={{ temperature: 'C', windSpeed: 'Km/h' }}
                                    showForecast
                                />
                            </Col>
                        </Row>
                    </div>
                </div>

                <div>
                    <Modal
                        title="Cập nhật thông tin cá nhân"
                        visible={isVisibleModal}
                        onCancel={() => setVisibleModal(false)}
                        footer={null}
                    >
                        <Form
                            form={form}
                            initialValues={{
                                username: userData?.username,
                                email: userData?.email,
                                phone: userData?.phone,
                                image: userData?.image,
                                image2: userData?.image_qr,
                            }}
                            onFinish={handleFormSubmit}
                        >
                            <Spin spinning={loading}>
                                <Form.Item
                                    label="Tên"
                                    name="username"
                                    rules={[
                                        {
                                            required: true,
                                            message: 'Vui lòng nhập username!',
                                        },
                                        {
                                            min: 2,
                                            max: 30,
                                            message: 'Tên phải có từ 2 đến 30 ký tự!',
                                        },
                                    ]}
                                >
                                    <Input />
                                </Form.Item>

                                <Form.Item label="Email" name="email" rules={[
                                    {
                                        required: true,
                                        message: 'Vui lòng nhập email!',
                                    },
                                    {
                                        type: 'email',
                                        message: 'Email không hợp lệ!',
                                    },
                                ]}>
                                    <Input />
                                </Form.Item>
                                <Form.Item label="Số điện thoại" name="phone" rules={[
                                    {
                                        required: true,
                                        message: 'Vui lòng nhập số điện thoại!',
                                    },
                                    {
                                        pattern: /^[0-9]{10}$/,
                                        message: "Số điện thoại phải có 10 chữ số và chỉ chứa số",
                                    },
                                ]}>
                                    <Input />
                                </Form.Item>
                                <Form.Item
                                    name="image"
                                    label="Chọn ảnh"
                                >
                                    <ImageUpload setLoading={setLoading} />
                                </Form.Item>

                                <Form.Item
                                    name="image2"
                                    label="Chọn ảnh QR"
                                >
                                    <ImageUpload setLoading={setLoading} />
                                </Form.Item>
                                <Form.Item>
                                    <Button type="primary" htmlType="submit">
                                        Cập nhật
                                    </Button>
                                </Form.Item>
                            </Spin>
                        </Form>
                    </Modal>
                </div>
            </Spin>
        </div >
    )
}

export default Profile;