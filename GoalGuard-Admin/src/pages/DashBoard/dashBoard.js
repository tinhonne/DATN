import {
    ContactsTwoTone,
    DashboardOutlined,
    EnvironmentTwoTone,
    FolderOpenTwoTone,
    HddTwoTone,
    HomeOutlined,
    NotificationTwoTone,
    ShopTwoTone,
    ShoppingTwoTone
} from '@ant-design/icons';
import {
    BackTop,
    Breadcrumb,
    Card,
    Col,
    Row,
    Spin
} from 'antd';
import React, { useEffect, useState } from 'react';
import dashBoardApi from "../../apis/dashBoardApi";
import "./dashBoard.css";
import fieldtypesApi from '../../apis/fieldtypesApi';
import areaManagementApi from '../../apis/areaManagementApi';
import productTypeAPI from '../../apis/productTypeApi';
import productAPI from '../../apis/productApi';
import tournamentApi from '../../apis/tournamentApi';
import courtsManagementApi from '../../apis/courtsManagementApi';
import userApi from '../../apis/userApi';
import statisticsApi from '../../apis/statisticsApi';
import bookingApi from '../../apis/bookingApi';
import { handleApiError } from '../../apis/apiError';


const DashBoard = () => {
    const [statisticList, setStatisticList] = useState([]);
    const [loading, setLoading] = useState(true);
    const [total, setTotalList] = useState();
    const [area, setArea] = useState(null);
    const [type, setType] = useState(null);
    const [tournament, setTournament] = useState(null);
    const [product, setProduct] = useState(null);
    const [courts, setCourts] = useState(null);
    const [userData, setUserData] = useState(null);
    const [statisticListSeller, setStatisticListSeller] = useState([]);
    const [bookingData, setBookingData] = useState([]);
    const [startDate, setStartDate] = useState('2025-01-01'); // Default start date
    const [endDate, setEndDate] = useState('2025-12-31');

    useEffect(() => {
        let active = true;
        const loadDashboard = async () => {
            try {
                const { user } = await userApi.getProfile();
                if (!active) return;
                setUserData(user);

                if (user.role === 'isSeller') {
                    const stats = await statisticsApi.getAllStatistics(user.id);
                    if (active) setStatisticListSeller(stats);
                    return;
                }
                if (user.role !== 'isAdmin') return;

                const load = async (request, update) => {
                    try {
                        const result = await request;
                        if (active) update(result);
                    } catch (error) {
                        handleApiError(error);
                    }
                };
                await Promise.all([
                    load(dashBoardApi.getAssetStatistics(), setStatisticList),
                    load(fieldtypesApi.getAllFieldTypes(), setTotalList),
                    load(productTypeAPI.getAllProductTypes(), setType),
                    load(productAPI.getAllProducts(), setProduct),
                    load(courtsManagementApi.getAllCourts(), setCourts),
                    load(areaManagementApi.getAllAreas(), setArea),
                    load(tournamentApi.getAllTournaments(), setTournament),
                ]);
            } catch (error) {
                handleApiError(error);
            } finally {
                if (active) setLoading(false);
            }
        };
        loadDashboard();
        return () => { active = false; };
    }, []);

    useEffect(() => {
        if (!userData || !startDate || !endDate || startDate > endDate) {
            setBookingData([]);
            return;
        }
        if (userData.role !== 'isAdmin' && userData.role !== 'isSeller') return;
        const ownerId = userData.role === 'isSeller' ? userData.id : undefined;
        let active = true;
        bookingApi.getDetailedRevenueReport(startDate, endDate, ownerId)
            .then(data => {
                if (active) setBookingData(data);
            })
            .catch(error => {
                if (active) {
                    setBookingData([]);
                    handleApiError(error);
                }
            });
        return () => { active = false; };
    }, [userData, startDate, endDate]);

    if (!userData) return <Spin spinning={loading} />;

    return (
        <div>
            <Spin spinning={loading}>
                <div className='container'>
                    <div style={{ marginTop: 20 }}>
                        <Breadcrumb>
                            <Breadcrumb.Item href="">
                                <HomeOutlined />
                            </Breadcrumb.Item>
                            <Breadcrumb.Item href="">
                                <DashboardOutlined />
                                <span>DashBoard</span>
                            </Breadcrumb.Item>
                        </Breadcrumb>
                    </div>

                    {userData.role === "isAdmin" ?
                        <>
                            <Row gutter={12} style={{ marginTop: 20 }}>
                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{statisticList?.userCount}</div>
                                                <div className='title_total'>Số thành viên</div>
                                            </div>
                                            <div>
                                                <ContactsTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>
                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{total?.length}</div>
                                                <div className='title_total'>Tổng loại sân</div>
                                            </div>
                                            <div>
                                                <NotificationTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>

                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{area?.length}</div>
                                                <div className='title_total'>Số khu vực</div>
                                            </div>
                                            <div>
                                                <EnvironmentTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>

                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{type?.length}</div>
                                                <div className='title_total'>Số loại dịch vụ</div>
                                            </div>
                                            <div>
                                                <ShoppingTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>
                            </Row>

                            <Row gutter={12} style={{ marginTop: 20 }}>
                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{product?.length}</div>
                                                <div className='title_total'>Số dịch vụ</div>
                                            </div>
                                            <div>
                                                <FolderOpenTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>
                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{tournament?.length}</div>
                                                <div className='title_total'>Tổng số giải đấu</div>
                                            </div>
                                            <div>
                                                <HddTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>

                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{courts?.length}</div>
                                                <div className='title_total'>Số lượng sân</div>
                                            </div>
                                            <div>
                                                <ShopTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>

                                {/* <Col span={6}>
                            <Card className="card_total" bordered={false}>
                                <div className='card_number'>
                                    <div>
                                        <div className='number_total'>{type?.length}</div>
                                        <div className='title_total'>Số loại dịch vụ</div>
                                    </div>
                                    <div>
                                        <ShopTwoTone style={{ fontSize: 48 }} />
                                    </div>
                                </div>
                            </Card>
                        </Col> */}
                            </Row>
                            <div className="container mx-auto p-8">
                                <h1 className="text-3xl font-bold mb-6 text-center text-gray-800">Báo Cáo Đặt Sân</h1>
                                <div className="flex justify-center mb-8">
                                    <input
                                        type="date"
                                        value={startDate}
                                        onChange={(e) => setStartDate(e.target.value)}
                                        className="mr-2 p-3 border rounded-md shadow-sm focus:ring focus:ring-blue-200 focus:border-blue-400"
                                    />
                                    <input
                                        type="date"
                                        value={endDate}
                                        onChange={(e) => setEndDate(e.target.value)}
                                        className="mr-2 p-3 border rounded-md shadow-sm focus:ring focus:ring-blue-200 focus:border-blue-400"
                                    />
                                </div>

                                {loading ? (
                                    <div className="flex justify-center items-center h-64">
                                        <div className="loader ease-linear rounded-full border-8 border-t-8 border-gray-200 h-16 w-16"></div>
                                    </div>
                                ) : (
                                    <div className="overflow-x-auto">
                                        <table className="min-w-full bg-white shadow-md rounded-lg overflow-hidden">
                                            <thead className="bg-gray-800 text-white">
                                                <tr>
                                                    <th className="py-3 px-6 text-left">Tên Sân</th>
                                                    <th className="py-3 px-6 text-left">Số Lượt Đặt</th>
                                                    <th className="py-3 px-6 text-left">Tổng Doanh Thu</th>
                                                </tr>
                                            </thead>
                                            <tbody className="text-gray-700">
                                                {bookingData?.map((item, index) => (
                                                    <tr key={index} className="border-b hover:bg-gray-100">
                                                        <td className="py-3 px-6">{item.court_name}</td>
                                                        <td className="py-3 px-6">{item.booking_count}</td>
                                                        <td className="py-3 px-6">{new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(item.total_revenue)}</td>
                                                    </tr>
                                                ))}
                                            </tbody>
                                        </table>
                                    </div>
                                )}
                            </div>
                        </> :
                        <>
                            <Row gutter={12} style={{ marginTop: 20 }}>
                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{statisticListSeller?.courts?.length}</div>
                                                <div className='title_total'>Số sân</div>
                                            </div>
                                            <div>
                                                <ContactsTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>
                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{statisticListSeller?.products?.length}</div>
                                                <div className='title_total'>Số sản phẩm</div>
                                            </div>
                                            <div>
                                                <NotificationTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>

                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{statisticListSeller?.tournaments?.length}</div>
                                                <div className='title_total'>Số giải đấu</div>
                                            </div>
                                            <div>
                                                <EnvironmentTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>

                                <Col span={6}>
                                    <Card className="card_total" bordered={false}>
                                        <div className='card_number'>
                                            <div>
                                                <div className='number_total'>{statisticListSeller?.bookings?.length || 0}</div>
                                                <div className='title_total'>Số lượt đặt sân</div>
                                            </div>
                                            <div>
                                                <ShoppingTwoTone style={{ fontSize: 48 }} />
                                            </div>
                                        </div>
                                    </Card>
                                </Col>
                            </Row>

                            <div className="container mx-auto p-8">
                                <h1 className="text-3xl font-bold mb-6 text-center text-gray-800">Báo Cáo Đặt Sân</h1>
                                <div className="flex justify-center mb-8">
                                    <input
                                        type="date"
                                        value={startDate}
                                        onChange={(e) => setStartDate(e.target.value)}
                                        className="mr-2 p-3 border rounded-md shadow-sm focus:ring focus:ring-blue-200 focus:border-blue-400"
                                    />
                                    <input
                                        type="date"
                                        value={endDate}
                                        onChange={(e) => setEndDate(e.target.value)}
                                        className="mr-2 p-3 border rounded-md shadow-sm focus:ring focus:ring-blue-200 focus:border-blue-400"
                                    />
                                </div>

                                {loading ? (
                                    <div className="flex justify-center items-center h-64">
                                        <div className="loader ease-linear rounded-full border-8 border-t-8 border-gray-200 h-16 w-16"></div>
                                    </div>
                                ) : (
                                    <div className="overflow-x-auto">
                                        <table className="min-w-full bg-white shadow-md rounded-lg overflow-hidden">
                                            <thead className="bg-gray-800 text-white">
                                                <tr>
                                                    <th className="py-3 px-6 text-left">Tên Sân</th>
                                                    <th className="py-3 px-6 text-left">Số Lượt Đặt</th>
                                                    <th className="py-3 px-6 text-left">Tổng Doanh Thu</th>
                                                </tr>
                                            </thead>
                                            <tbody className="text-gray-700">
                                                {bookingData?.map((item, index) => (
                                                    <tr key={index} className="border-b hover:bg-gray-100">
                                                        <td className="py-3 px-6">{item.court_name}</td>
                                                        <td className="py-3 px-6">{item.booking_count}</td>
                                                        <td className="py-3 px-6">{new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(item.total_revenue)}</td>
                                                    </tr>
                                                ))}
                                            </tbody>
                                        </table>
                                    </div>
                                )}
                            </div>

                        </>
                    }
                </div>
                <BackTop style={{ textAlign: 'right' }} />
            </Spin>
        </div >
    )
}

export default DashBoard;