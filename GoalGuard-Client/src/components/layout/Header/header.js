
import { BarsOutlined, BellOutlined } from '@ant-design/icons';
import { Badge, Button, Layout, List, Popover, Row } from 'antd';
import React, { useEffect, useState } from 'react';
import { NavLink, useHistory, useLocation } from "react-router-dom";
import DropdownAvatar from "../../DropdownMenu/dropdownMenu";
import styles from './header.module.css';
import bookingApi from '../../../apis/bookingApi';

const { Header } = Layout;

function Topbar() {

  const [notices, setNotices] = useState([]);
  const [noticeError, setNoticeError] = useState(false);
  const [loadingNotices, setLoadingNotices] = useState(false);
  const [, setVisibleDrawer] = useState(false);
  const history = useHistory();
  const location = useLocation();
  const token = localStorage.getItem('token');

  const handleLink = (link) => {
    setVisibleDrawer(false);
    history.push(link);
  };

  const showDrawer = () => {
    setVisibleDrawer(true);
  };

  const loadNotices = React.useCallback(async () => {
    if (!token) {
      setNotices([]);
      return;
    }
    setLoadingNotices(true);
    try {
      const result = await bookingApi.getCourtCancellationNotices();
      if (localStorage.getItem('token') === token) {
        setNotices(Array.isArray(result) ? result : []);
        setNoticeError(!Array.isArray(result));
      }
    } catch {
      setNoticeError(true);
    } finally {
      setLoadingNotices(false);
    }
  }, [token]);

  useEffect(() => {
    loadNotices();
  }, [loadNotices, location.pathname]);

  const cancellationList = (
    <List
      style={{ width: 300, maxHeight: 330, overflowY: 'auto' }}
      loading={loadingNotices}
      locale={{ emptyText: noticeError ? 'Không tải được thông báo' : 'Chưa có thông báo hủy sân' }}
      dataSource={notices}
      rowKey="bookingId"
      renderItem={notice => (
        <List.Item>
          <List.Item.Meta
            title={'Lịch #' + notice.bookingId + ' đã bị hủy'}
            description={
              <>
                <div>Sân {notice.courtName} đã ngừng hoạt động.</div>
                <div>{notice.bookingDate} · {notice.startTime.slice(0, 5)}–{notice.endTime.slice(0, 5)}</div>
                {notice.paid && <div>Lịch đã thanh toán. Vui lòng liên hệ để được hỗ trợ.</div>}
              </>
            }
          />
        </List.Item>
      )}
    />
  );

  return (
    <Header
      style={{ background: "#FFFFFF" }}
      className={styles.header}
    >
      <div className="">
        <img style={{ color: "#000000", fontSize: 15, height: 55, width: 200, cursor: "pointer" }} src="https://png.pngtree.com/png-clipart/20250607/original/pngtree-championship-badminton-logo-with-crown-element-png-image_21135382.png" onClick={() => handleLink("/home")}></img>
      </div>
      <BarsOutlined className={styles.bars} onClick={showDrawer} />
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
         
       
          <Row align="middle" gutter={12}>
            {token && (
              <Popover title="Thông báo hủy sân" content={cancellationList} trigger="click" placement="bottomRight"
                onVisibleChange={open => { if (open) loadNotices(); }}>
                <Badge count={notices.length}>
                  <Button aria-label="Thông báo hủy sân" type="text" icon={<BellOutlined />} />
                </Badge>
              </Popover>
            )}
            <DropdownAvatar key="avatar" />
          </Row>
      
        </div>
      </div>
     
    </Header >
  );
}

export default Topbar;
