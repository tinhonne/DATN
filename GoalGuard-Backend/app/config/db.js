const mysql = require('mysql2/promise');

const db = mysql.createPool({
    host: '127.0.0.1',
    user: 'root1',
    password: '123456',
    database: 'goalguard'
});

module.exports = db;
