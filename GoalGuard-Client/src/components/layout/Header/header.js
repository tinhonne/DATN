import { NotificationBell } from '../../Notifications';
import { Layout, Row } from 'antd';
import React from 'react';
import { NavLink, useHistory } from 'react-router-dom';
import DropdownAvatar from '../../DropdownMenu/dropdownMenu';
import styles from './header.module.css';

const { Header } = Layout;

function Topbar() {
  const history = useHistory();
  const handleLink = link => history.push(link);

  return (
    <Header
      style={{ background: "#FFFFFF" }}
      className={styles.header}
    >
      <div className="">
        <img style={{ color: "#000000", fontSize: 15, height: 55, width: 200, cursor: "pointer" }} src="https://png.pngtree.com/png-clipart/20250607/original/pngtree-championship-badminton-logo-with-crown-element-png-image_21135382.png" onClick={() => handleLink("/home")}></img>
      </div>

      <div className={styles.navmenu} style={{ marginLeft: 15 }}>
        <NavLink className={styles.navlink} to="/home" activeStyle>
          Trang chủ
        </NavLink>
        <NavLink className={styles.navlink} to="/product-list/1" activeStyle>
        Tìm Sân
        </NavLink>
        <NavLink className={styles.navlink} to="/news" activeStyle>
          Sự kiện
        </NavLink>
        <NavLink className={styles.navlink} to="/tournament" activeStyle>
          Giải đấu
        </NavLink>
        <NavLink className={styles.navlink} to="/contact" activeStyle>
          Liên hệ
        </NavLink>
        <NavLink className={styles.navlink} to="/rule-system" activeStyle>
          Quy định hệ thống
        </NavLink>
        
      </div>
      <div className={styles.logBtn}>
        <div style={{ position: 'relative', display: 'flex', float: 'right', alignItems: "center", cursor: 'pointer' }}>
         
       
          <Row align="middle" gutter={12} wrap={false}>
            <NotificationBell />
            <DropdownAvatar key="avatar" />
          </Row>
      
        </div>
      </div>
     
    </Header >
  );
}

export default Topbar;
