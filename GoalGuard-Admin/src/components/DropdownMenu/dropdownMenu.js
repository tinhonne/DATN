import { LogoutOutlined, SettingOutlined, UserOutlined } from '@ant-design/icons';
import { Avatar, Dropdown, Menu } from 'antd';
import React, { useEffect } from 'react';
import { useCurrentUser } from '../../utils/currentUser';
import { useHistory } from "react-router-dom";
import userApi from "../../apis/userApi";
import "./dropdownMenu.css";

function DropdownAvatar() {

  const userData = useCurrentUser();
  let history = useHistory();

  const Logout = async () => {
    localStorage.clear();
    window.location.reload();
  }

  useEffect(() => {
    if (localStorage.getItem('token')) {
      userApi.getProfile().catch(() => { /* Axios handles API errors. */ });
    }
  }, []);

  const handleRouter = (link) => {
    history.push(link);
  }

  const avatar = (
    <Menu>
      <Menu.Item icon={<UserOutlined />} >
        <a target="_blank" rel="noopener noreferrer" onClick={() => handleRouter("/profile")}>
          Trang cá nhân
        </a>
      </Menu.Item>
      {userData?.id != null && <Menu.Item icon={<SettingOutlined />} >
      <a target="_blank" rel="noopener noreferrer" onClick={() => handleRouter("/change-password/"+ userData?.id)}>
         Thay đổi mật khẩu
        </a>
      </Menu.Item>}
      <Menu.Item key="3" icon={<LogoutOutlined />} onClick={Logout}  >
        <a target="_blank" rel="noopener noreferrer" >
          Thoát
        </a>
      </Menu.Item>
    </Menu>
  );


  return (
    <Dropdown key="avatar" placement="bottomCenter" overlay={avatar} arrow>
      <button type="button" className="gg-admin-account" aria-label="Menu tài khoản">
        <Avatar size={40} src={userData?.image} />
        <span className="gg-admin-account-name" title={userData?.username}>
          {userData?.username}
        </span>
      </button>
    </Dropdown>
  );
};

export default DropdownAvatar;