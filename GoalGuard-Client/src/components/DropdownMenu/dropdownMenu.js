import { loginPathForCourt } from '../../utils/courtNavigation';
import { LogoutOutlined, SettingOutlined, ShoppingCartOutlined, UserOutlined } from '@ant-design/icons';
import { Dropdown, Menu } from 'antd';
import React from 'react';
import { useCurrentUser } from '../../utils/currentUser';
import './dropdownMenu.css';
import { useHistory } from "react-router-dom";
import styles from '../layout/Header/header.module.css';

function DropdownAvatar() {

  const userData = useCurrentUser();

  let history = useHistory();

  const Logout = async () => {
    localStorage.clear();
    history.push("/");
    window.location.reload(false);
  }

  const Login = () => {
    history.push(loginPathForCourt(history.location.pathname));
  }

  const handleRouter = (link) => {
    history.push(link);
  }

  const avatarPrivate = (
    <Menu>
      <Menu.Item icon={<UserOutlined />}  >
        <a target="_blank" rel="noopener noreferrer" onClick={() => handleRouter("/profile")}>
          Trang cá nhân
        </a>
      </Menu.Item>
      {userData?.id != null && (
        <Menu.Item
          key="change-password"
          icon={<SettingOutlined />}
          onClick={() => handleRouter(`/change-password/${userData.id}`)}
        >
          Thay đổi mật khẩu
        </Menu.Item>
      )}
      <Menu.Item icon={<ShoppingCartOutlined />}  >
        <a target="_blank" rel="noopener noreferrer" onClick={() => handleRouter("/cart-history")}>
          Danh sách đặt sân
        </a>
      </Menu.Item>
           <Menu.Item icon={<ShoppingCartOutlined />}  >
        <a target="_blank" rel="noopener noreferrer" onClick={() => handleRouter("/order-history")}>
          Danh sách đặt dịch vụ 
        </a>
      </Menu.Item>
      <Menu.Item key="3" icon={<LogoutOutlined />} onClick={Logout}  >
        <a target="_blank" rel="noopener noreferrer" >
          Đăng xuất
        </a>
      </Menu.Item>
    </Menu>
  );

  return (
    <div>
      {userData ?
        <Dropdown key="avatar" placement="bottomRight" overlay={avatarPrivate} arrow>
          <button type="button" className="gg-client-account" aria-label="Menu tài khoản">
            <span className="gg-client-account-name" title={userData.username}>
              {userData.username}
            </span>
          </button>
        </Dropdown>
        :
        <span
          className={styles.loginSpan}
          onClick={Login}
        >
          Đăng nhập
        </span>
      }
    </div>
  );
};

export default DropdownAvatar;
