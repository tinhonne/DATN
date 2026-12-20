import { courtQuery, destinationAfterLogin } from '../../utils/courtNavigation';
import { handleApiError } from '../../apis/apiError';
import React, { useState } from 'react';
import "./login.css";
import userApi from "../../apis/userApi";
import { useHistory, Link } from "react-router-dom";
import { UserOutlined, LockOutlined } from '@ant-design/icons';
import { Form, Input, Button, Modal, Divider, Row, notification } from 'antd';

const Login = () => {
  const [form] = Form.useForm();

  const [forgotPasswordModalVisible, setForgotPasswordModalVisible] = useState(false);
  const [forgotPasswordForm] = Form.useForm();
  let history = useHistory();

  const onFinish = async (values) => {
    try {
      const response = await userApi.login(values.email, values.password);
      if (response.user.status === "noactive") {
        notification.warning({ message: 'Tài khoản chưa được kích hoạt. Vui lòng liên hệ quản trị viên.' });
        return;
      }
      if (response.user.role !== "isClient") {
        notification.error({ message: 'Bạn không có quyền truy cập vào hệ thống' });
        return;
      }
      history.replace(destinationAfterLogin(history.location.search));
    } catch (error) {
      handleApiError(error, form);
    }
  };

  const showForgotPasswordModal = () => {
    setForgotPasswordModalVisible(true);
  };

  const handleForgotPasswordCancel = () => {
    setForgotPasswordModalVisible(false);
  };

  const handleForgotPasswordSubmit = async (values) => {
    try {
      const data = {
        "email": values.email
      }
      await userApi.forgotPassword(data);
      notification.success({
        message: 'Thông báo',
        description: 'Đã gửi đường dẫn đổi mật khẩu qua email.',
      });
      setForgotPasswordModalVisible(false);
    } catch (error) {
        handleApiError(error, forgotPasswordForm);
    }
  };

  return (
    <div className="login-page">
      <Row xl={6} lg={10} md={10} sm={16} xs={20} style={{ margin: 'auto' }}>
        <Form
            form={form}
          style={{ marginBottom: 8 }}
          name="normal_login"
          className="login-form"
          initialValues={{
            remember: true,
          }}
          onFinish={onFinish}
        >
          <Form.Item style={{ marginBottom: 3 }}>
            <Divider style={{ marginBottom: 5, fontSize: 19 }} orientation="center">CHÀO MỪNG BẠN ĐẾN VỚI HỆ THỐNG!</Divider>
          </Form.Item>
          <Form.Item style={{ marginBottom: 16, textAlign: "center" }}>
            <p className="text">Vui lòng đăng nhập để tiếp tục</p>
          </Form.Item>
          <Form.Item
            style={{ marginBottom: 20 }}
            name="email"
            rules={[
              {
                required: true,
                message: 'Vui lòng nhập email!',
              },
              {
                type: 'email',
                message: 'Email không hợp lệ!',
              },
            ]}
          >
            <Input
              style={{ height: 34, borderRadius: 5 }}
              prefix={<UserOutlined className="siteformitemicon" />}
              placeholder="Email" />
          </Form.Item >
          <Form.Item
            style={{ marginBottom: 8 }}
            name="password"
            rules={[
              {
                required: true,
                message: 'Vui lòng nhập mật khẩu!',
              },
            ]}
          >
            <Input.Password
              prefix={<LockOutlined className="siteformitemicon" />}
              type="password"
              placeholder="Password"
              style={{ height: 34, borderRadius: 5 }}
            />
          </Form.Item>

          <Form.Item style={{ width: '100%', marginTop: 30 }}>
            <Button className="button" type="primary" htmlType="submit"  >
              Đăng Nhập
            </Button>
          </Form.Item>

          <Form.Item style={{ textAlign: 'center' }}>
              <a onClick={showForgotPasswordModal}>Quên mật khẩu?</a>
            </Form.Item>

          <Form.Item >
            <Link className='link-register' to={'/register' + courtQuery(history.location.search)}>Đăng ký tài khoản</Link>
          </Form.Item>
        </Form>
      </Row>

      <Modal
          title="Quên mật khẩu"
          visible={forgotPasswordModalVisible}
          onCancel={handleForgotPasswordCancel}
          footer={[
            <Button key="back" onClick={handleForgotPasswordCancel}>
              Hủy
            </Button>,
            <Button key="submit" type="primary" onClick={() => forgotPasswordForm.submit()}>
              Gửi đường dẫn đổi mật khẩu
            </Button>,
          ]}
        >
          <Form
            name="forgot_password"
            onFinish={handleForgotPasswordSubmit}
            form={forgotPasswordForm}
          >
            <Form.Item
              name="email"
              rules={[
                {
                  type: 'email',
                  message: 'Email không hợp lệ',
                },
                {
                  required: true,
                  message: 'Vui lòng nhập email',
                },
              ]}
            >
              <Input prefix={<UserOutlined />} placeholder="Email" />
            </Form.Item>
          </Form>
        </Modal>
    </div>
  );
};

export default Login;



