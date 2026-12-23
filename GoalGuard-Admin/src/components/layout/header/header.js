import React from 'react';
import { NotificationBell } from '../../Notifications';
import MenuDropdown from '../../DropdownMenu/dropdownMenu';
import './header.css';

function Topbar() {
  return (
    <header className="gg-admin-header">
      <a className="gg-admin-brand" href="#">
        <img alt="Admin" src="https://logos.textgiraffe.com/logos/logo-name/Admin-designstyle-pastel-m.png" />
      </a>
      <div className="gg-admin-header-actions">
        <NotificationBell />
        <MenuDropdown key="image" />
      </div>
    </header>
  );
}

export default Topbar;
