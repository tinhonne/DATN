import { loginPathForCourt } from '../../../utils/courtNavigation';
import { handleApiError } from '../../../apis/apiError';
import {
    Breadcrumb, Button, Card, Carousel, Col, Form,
    Modal, Row,
    Spin,
    notification, TimePicker, DatePicker, Select, Calendar
} from "antd";
import { Rate, Input } from "antd";
import reviewApi from "../../../apis/reviewApi";
import Paragraph from "antd/lib/typography/Paragraph";
import React, { useEffect, useState } from "react";
import { useHistory, useParams } from "react-router-dom";
import courtsManagementApi from "../../../apis/courtsManagementApi";
import triangleTopRight from "../../../assets/icon/Triangle-Top-Right.svg";
import { numberWithCommas } from "../../../utils/common";
import bookingApi from "../../../apis/bookingApi";
import productAPI from "../../../apis/productApi";
import orderAPI from "../../../apis/orderApi";

import moment from "moment";
const { Option } = Select;
const ProductDetail = () => {
    const { id } = useParams();
    return <CourtDetails key={id} id={id} />;
};

const CourtDetails = ({ id }) => {
    const [productDetail, setProductDetail] = useState([]);
    const [recommend, setRecommend] = useState([]);
    const [loading, setLoading] = useState(true);
    const [form] = Form.useForm();
    const history = useHistory();
    const handleReadMore = (id) => {
        history.push("/product-detail/" + id);
    };
    const [bookingCourt, setBookingCourt] = useState(null);
    const [userData] = useState(() => localStorage.getItem('token')
        ? JSON.parse(localStorage.getItem('user') || 'null') : null);
    // ===================== REVIEW STATE =====================
const [reviewList, setReviewList] = useState([]);
const [newRating, setNewRating] = useState(0);
const [newComment, setNewComment] = useState("");
const [editingReview, setEditingReview] = useState(null);




//dich vu
const [serviceList, setServiceList] = useState([]);
const [openServiceModal, setOpenServiceModal] = useState(false);
const [serviceQuantity, setServiceQuantity] = useState(1);
const [selectedService, setSelectedService] = useState(null);




// Gửi review
const handleSubmitReview = async () => {
    // 1. Kiểm tra đăng nhập
    if (!userData?.id) {
        return notification.error({
            message: "Thông báo",
            description: "Vui lòng đăng nhập để đánh giá!",
        });
    }

    // 2. Kiểm tra rating
    if (newRating === 0) {
        return notification.error({
            message: "Thông báo",
            description: "Vui lòng chọn số sao!",
        });
    }

    try {
        const body = {
            rating: newRating,
            review_text: newComment,
            id_customer: userData.id,
            id_courts: Number(id)
        };

        if (editingReview) {
            // TRƯỜNG HỢP CHỈNH SỬA
            await reviewApi.updateReview(editingReview.id_reviews, body);
            notification.success({
                message: "Thông báo",
                description: "Đã cập nhật đánh giá thành công!"
            });
        } else {
            // TRƯỜNG HỢP THÊM MỚI
            await reviewApi.addReview(body);
            notification.success({
                message: "Đã gửi đánh giá",
                description: "Cảm ơn bạn đã chia sẻ!"
            });
        }

        // 3. Reset form và cập nhật lại danh sách hiển thị
        setEditingReview(null);
        setNewRating(0);
        setNewComment("");
        
        // Gọi lại API lấy danh sách review mới nhất
        const res = await reviewApi.getReviewsByCourt(Number(id));
        setReviewList(res || []);
        
    } catch (err) {
        handleApiError(err);
    }
};


// Hàm xóa
const handleDeleteReview = async (reviewId) => {
    try {
        await reviewApi.deleteReview(reviewId, userData.id);
        notification.success({ message: "Đã xóa đánh giá" });
        // Load lại danh sách
        const res = await reviewApi.getReviewsByCourt(Number(id));
        setReviewList(res || []);
    } catch (err) {
        handleApiError(err);
    }
};

// Hàm mở form sửa
const handleEditClick = (rv) => {
    setEditingReview(rv);
    setNewRating(rv.rating);
    setNewComment(rv.review_text);
};

const handleOrderService = async (service) => {
    const user = localStorage.getItem("user");
    if (!user) {
        notification.error({
            message: "Thông báo",
            description: "Vui lòng đăng nhập để đặt dịch vụ!",
        });
        return history.push(loginPathForCourt(history.location.pathname));
    }

    try {
        const totalPrice = service.price * serviceQuantity;
        const user = JSON.parse(localStorage.getItem("user"));
        const courtId = Number(id);
        await orderAPI.placeOrder({
            userId: user.id, 
            courtId: Number(courtId),
            productId: service.id,
            quantity: serviceQuantity,
            totalPrice,
            paymentMethod: "Thanh toán VNPAY",
        });

        notification.success({
            message: "Thành công",
            description: "Hãy vào giỏ hàng hoàn tất thanh toán!",
        });

        setOpenServiceModal(false);
        setSelectedService(null);
        setServiceQuantity(1);
    } catch (err) {
        handleApiError(err);
    }
};



    useEffect(() => {
        let active = true;
        const load = async (request, update) => {
            try {
                const data = await request;
                if (active) update(data);
            } catch (error) {
                if (active) handleApiError(error);
            }
        };

        const loadDetails = async () => {
            setLoading(true);
            try {
                const court = await courtsManagementApi.getCourtById(id);
                if (!active) return;
                setProductDetail(court);
                if (Number(court.review_count) === 0) {
                    setReviewList([]);
                } else {
                    load(reviewApi.getReviewsByCourt(Number(id)), setReviewList);
                }
                if (court.id_users) load(productAPI.getProductByUserId(court.id_users), setServiceList);
                if (userData?.id) load(bookingApi.getBookingByCourt(id), setBookingCourt);
            } catch (error) {
                if (active) handleApiError(error);
            } finally {
                if (active) setLoading(false);
            }
        };
        loadDetails();
        load(courtsManagementApi.getAllCourts(), courts => setRecommend(
            courts.filter(court => String(court.id) !== id && court.approval_status === 'approved')
        ));
        window.scrollTo(0, 0);
        return () => { active = false; };
    }, [id, userData]);

    const handleCancel = (type) => {
        if (type === "create") {
            setOpenModalCreate(false);
        } else {
        }
        console.log('Clicked cancel button');
    };


    const handleOkUser = async (values) => {
        if (!userData?.id || !localStorage.getItem('token')) return history.push(loginPathForCourt(history.location.pathname));
        setLoading(true);
        try {
            const categoryList = {
                booking_date: values.booking_date.format('YYYY-MM-DD'),
                payment_method: values.payment_method,
                start_time: values.start_time.format('HH:mm'),
                end_time: values.end_time.format('HH:mm'),
                user_id: userData.id,
                court_id: Number(id),
            };
            await bookingApi.bookCourt(categoryList);
            form.resetFields();
            notification.success({
                message: "Thông báo",
                description: "Đặt sân thành công, hãy vào giỏ hàng để thanh toán",
            });
            setOpenModalCreate(false);
            setProductDetail(prev => ({ ...prev, booking_count: Number(prev.booking_count || 0) + 1 }));
            bookingApi.getBookingByCourt(id).then(setBookingCourt).catch(error => handleApiError(error));
        } catch (error) {
            handleApiError(error, form);
        } finally {
            setLoading(false);
        }
    }

    const [openModalCreate, setOpenModalCreate] = useState(false);

    const showModal = () => {
        if (!userData?.id) return history.push(loginPathForCourt(history.location.pathname));
        setOpenModalCreate(true);
    };

    const isButtonDisabled = productDetail.status !== 'active' ? true : false;
    const buttonText = isButtonDisabled ? 'Sân đang đóng' : 'Đặt sân nhanh';

    function disabledDate(current) {
        // Vô hiệu hóa tất cả các ngày quá khứ
        return current && current < moment().startOf('day');
    }

    return (
        <div>
            <Spin spinning={loading && !productDetail.id}>
                <Card className="container_details">
                    <div className="product_detail">
                        <div style={{ marginLeft: 5, marginBottom: 10 }}>
                            <Breadcrumb>
                                <Breadcrumb.Item href="http://localhost:3500/home">
                                    {/* <HomeOutlined /> */}
                                    <span>Trang chủ</span>
                                </Breadcrumb.Item>
                                <Breadcrumb.Item href={"/product-list/" + (productDetail.id_areas || 1)}>
                                    {/* <AuditOutlined /> */}
                                    <span>sân thể thao</span>
                                </Breadcrumb.Item>
                                <Breadcrumb.Item href="">
                                    <span>{productDetail.name}</span>
                                </Breadcrumb.Item>
                            </Breadcrumb>
                        </div>
                        <hr></hr>
                        <Row gutter={12} style={{ marginTop: 20, marginBottom: 20 }}>
                            <Col span={13}>
                                {productDetail?.slide?.length > 0 ? (
                                    <Carousel autoplay className="carousel-image">
                                        {productDetail.slide.map((item) => (
                                            <div className="img" key={item}>
                                                <img
                                                    style={{ width: '100%', objectFit: 'contain', height: '500px' }}
                                                    src={item}
                                                    alt=""
                                                />
                                            </div>
                                        ))}
                                    </Carousel>
                                ) : (
                                    <Card className="card_image" bordered={false}>
                                        <img src={productDetail.image} />
                                        <div className="promotion"></div>
                                    </Card>
                                )}
                            </Col>
                            <Col span={11}>
                                <div className="price" style={{ paddingBottom: 10 }}>
                                    <h1 className="product_name">{productDetail.name}</h1>
                                </div>
                                <Card
                                    className="card_total"
                                    bordered={false}
                                    style={{ width: "90%" }}
                                >
                                    
                                    <div className="price_product" >
                                        {Number(productDetail?.price)?.toLocaleString("vi", {
                                            style: "currency",
                                            currency: "VND",
                                        })}/giờ
                                    </div>
                                         <hr />
                        <div className="describe">
                            <div className="title_total" style={{ fontSize: 20, marginTop: 10, marginBottom: 10, fontWeight: 'bold' }}>
                                Giới thiệu: "{productDetail.name}"
                            </div>
                            <div
                                className="describe_detail_description"
                                dangerouslySetInnerHTML={{ __html: 'Địa chỉ: '+ productDetail.description }}
                            ></div>
                           
                        </div>
                        {/* SỐ LƯỢT ĐẶT SÂN */}
<div
    className="court-booking-count"
    style={{
        marginTop: 12,
        display: "flex",
        alignItems: "center",
        gap: 8,
        fontSize: 14,
        color: "#555",
    }}
>
    {productDetail?.booking_count > 0 ? (
        <>
            <span>
                Số Lượt Đặt Sân: <b style={{ color: "#1677ff" }}>
                    {productDetail.booking_count}
                </b> Lượt
            </span>
        </>
    ) : (
        <span style={{ fontStyle: "italic", color: "#999" }}>
            Hãy là người đặt sân đầu tiên 
        </span>
    )}
</div>

                        <div className="describe">
                        {/*  ĐÁNH GIÁ SÂN */}
                        <div
                            className="court-rating"
                            style={{
                                marginTop: 16,
                                paddingTop: 12,
                                borderTop: "1px solid #eee",
                                display: "flex",
                                alignItems: "center",
                                gap: 10,
                            }}
                        >
                            {productDetail.review_count > 0 ? (
                                <>
                                    <Rate
                                        allowHalf
                                        disabled
                                        value={productDetail.avg_rating}
                                        style={{ fontSize: 18 }}
                                    />
                                    <span style={{ fontSize: 14, color: "#555" }}>
                                        {productDetail.avg_rating}/5
                                    </span>
                                    <span style={{ fontSize: 13, color: "#999" }}>
                                        ({productDetail.review_count} đánh giá)
                                    </span>
                                </>
                            ) : (
                                <span style={{ fontSize: 14, color: "#999", fontStyle: "italic" }}>
                                    Chưa có đánh giá
                                </span>
                            )}
                        </div>
                    </div>


                                   



                     <div className="box_cart_1" style={{ display: "flex", gap: 12 }}>
                        <Button
                            type="primary"
                            size="large"
                            onClick={showModal}
                            disabled={isButtonDisabled}
                        >
                            {buttonText}
                        </Button>

                        <Button
                            type="default"
                            size="large"
                            onClick={() => setOpenServiceModal(true)}
                        >
                            Đặt dịch vụ
                        </Button>
                    </div>

                                </Card>
                            </Col>
                        </Row>
                        <hr />
                        <div className="title_total" style={{ fontSize: 20, marginTop: 10, marginBottom: 10, fontWeight: 'bold' }}>
                            Lịch sân đã đặt:
                        </div>
                        {!userData?.id ? <p>Đăng nhập để xem lịch đặt sân.</p> : bookingCourt && (
                        <Calendar
                            dateCellRender={(date) => {
                                const dateEvents = bookingCourt.filter((booking) => moment(booking.booking_date).isSame(date, 'day'));
                                return (
                                    <div>
                                        {dateEvents.map((booking, index) => (
                                            <div key={index}>
                                                <p>Lịch số: {index + 1}</p>
                                                <p>Giờ bắt đầu: {moment(booking.start_time, 'HH:mm').format('HH:mm')}</p>
                                                <p>Giờ kết thúc: {moment(booking.end_time, 'HH:mm').format('HH:mm')}</p>
                                            </div>
                                        ))}
                                    </div>
                                );
                            }}
                        />
                        )}





                   
                        <hr />
                       

                        {/* REVIEW SECTION */}
                                <div style={{ marginTop: 20 }}>
                                <h2>Đánh giá & Nhận xét</h2>
                                <Card style={{ marginTop: 15, marginBottom: 25 }}>
                                    <Rate value={newRating} onChange={setNewRating} />
                                    <Input.TextArea
                                    value={newComment}
                                    onChange={(e) => setNewComment(e.target.value)}
                                    rows={3}
                                    placeholder="Nhập cảm nhận của bạn..."
                                    />
                                    <Button type="primary" style={{ marginTop: 10 }} onClick={handleSubmitReview}>
                                    Gửi đánh giá
                                    </Button>
                                </Card>


{(reviewList || []).length === 0 ? (
  <p>Chưa có đánh giá nào. Hãy là người đầu tiên!</p>
) : (
  (reviewList || []).map((rv) => (
   <Card key={rv.id_reviews} style={{ marginBottom: 12 }}>
        <div style={{ display: "flex", gap: 12, alignItems: "center", marginBottom: 10 }}>
            {/* Hiển thị Avatar */}
            <img 
                src={rv.user_avatar || "https://via.placeholder.com/40"} 
                alt="avatar" 
                style={{ width: 40, height: 40, borderRadius: "50%", objectFit: "cover" }}
            />
            <div style={{ flex: 1 }}>
                <div style={{ display: "flex", justifyContent: "space-between" }}>
                    <strong>{rv.user_name}</strong>
                    <Rate disabled value={rv.rating} style={{ fontSize: 14 }} />
                </div>
            </div>
        </div>
        
        <p style={{ marginLeft: 52 }}>{rv.review_text}</p>
        
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginLeft: 52 }}>
            <small style={{ color: "#888" }}>
                {rv.created_at ? moment(rv.created_at).format("DD/MM/YYYY HH:mm") : 'Chưa có ngày'}
            </small>
            
            {userData?.id === rv.id_customer && (
                <div style={{ display: "flex", gap: 10 }}>
                    <Button type="link" size="small" onClick={() => handleEditClick(rv)}>Sửa</Button>
                    <Button type="link" size="small" danger onClick={() => handleDeleteReview(rv.id_reviews)}>Xóa</Button>
                </div>
            )}
        </div>
    </Card>
    
  ))
)}


 <div className="price" style={{ marginTop: 20, fontSize: 20 }}>
                            <h1 className="product_name" style={{ fontWeight: 'bold' }}>Sân bạn có thể quan tâm</h1>
                        </div>
                            
                         
                        </div>
     



                        <Row
                            style={{ marginTop: 40 }}
                            className="row-product"
                        >
                            {recommend?.map((item) => (
                                <Col
                                    xl={{ span: 6 }}
                                    lg={{ span: 6 }}
                                    md={{ span: 12 }}
                                    sm={{ span: 12 }}
                                    xs={{ span: 24 }}
                                    onClick={() => handleReadMore(item.id)}
                                    key={item.id}
                                >
                                    <div className="show-product" style={{ marginRight: 15 }}>
                                        {item.image ? (
                                            <img className="image-product" src={item.image} />
                                        ) : (
                                            <img
                                                className="image-product"
                                                src={require("../../../assets/image/NoImageAvailable.jpg")}
                                            />
                                        )}
                                        <div className='wrapper-products'>
                                            <Paragraph
                                                className='title-product'
                                                ellipsis={{ rows: 2 }}
                                            >
                                                {item.name}
                                            </Paragraph>
                                             <div className="truncate" style={{ display: "flex", alignItems: "center", gap: 6 }}>
                                                                    {item.avg_rating > 0 ? (
                                                                      <>
                                                                        <Rate
                                                                          allowHalf
                                                                          disabled
                                                                          value={item.avg_rating}
                                                                          style={{ fontSize: 14 }}
                                                                        />
                                                                        <span style={{ fontSize: 12, color: "#666" }}>
                                                                          {item.avg_rating}/5 (   {item.review_count} đánh giá)
                                                                        </span>
                                                                      </>
                                                                    ) : (
                                                                      <span style={{ fontSize: 12, color: "#999", fontStyle: "italic" }}>
                                                                        Chưa có đánh giá
                                                                      </span>
                                                                    )}
                                                                  </div>
                                                                   {/*Count LƯỢT ĐẶT SÂN */}
                      <div className="booking-info">
                        {item.booking_count > 0 ? (
                          <span className="booking-count">
                            Số Lượt Đặt: {item.booking_count} lượt
                          </span>
                        ) : (
                          <span className="booking-new">
                            Hãy là người đặt đầu tiên
                          </span>
                        )}
                      </div>
                      <div className="address-multiline">
                                            Địa Chỉ: {item.description}
                                        </div>
                                            <div>Khu vực: {item.area}</div>
                                            <div>Loại sân: {item.field_type}</div>

                                            <div className="price-amount">
                                                <Paragraph className='price-product'>
                                                    {numberWithCommas(item.price)}đ/giờ
                                                </Paragraph>
                                            </div>
                                        </div>


                                    </div>
                                    <Paragraph
                                        className="badge"
                                        style={{ position: "absolute", top: 10, left: 9 }}
                                    >
                                        
                                        <span>Gợi ý</span>
                                        <img src={triangleTopRight} />
                                    </Paragraph>
                                </Col>
                            ))}
                        </Row>
                    </div>

                    <Modal
                        title="Tạo đơn đặt sân mới"
                        visible={openModalCreate}
                        style={{ top: 100 }}
                        onOk={() => {
                            form
                                .validateFields()
                                .then((values) => {
                                    handleOkUser(values);
                                })
                                .catch((info) => {
                                    console.log('Validate Failed:', info);
                                });
                        }}
                        onCancel={() => handleCancel("create")}
                        confirmLoading={loading}
                        okText="Hoàn thành"
                        cancelText="Hủy"
                        width={600}
                    >
                        <Form
                            form={form}
                            name="courtBookingCreate"
                            layout="vertical"
                            initialValues={{
                                payment_method: 'Thanh toán VNPAY',
                            }}
                            scrollToFirstError
                        >
                            <Spin spinning={loading}>

                                <Form.Item
                                    name="booking_date"
                                    label="Ngày đặt sân"
                                    rules={[
                                        {
                                            required: true,
                                            message: 'Vui lòng chọn ngày đặt sân!',
                                        },
                                    ]}
                                    style={{ marginBottom: 10 }}
                                >
                                    <DatePicker
                                        style={{ width: '100%' }}
                                        disabledDate={disabledDate}
                                    />
                                </Form.Item>
                                <Form.Item
                                    name="start_time"
                                    label="Giờ bắt đầu"
                                    rules={[
                                        {
                                            required: true,
                                            message: 'Vui lòng chọn giờ bắt đầu!',
                                        },
                                    ]}
                                    style={{ marginBottom: 10 }}
                                >
                                    <TimePicker
                                        style={{ width: '100%' }}
                                        format="HH:mm"
                                        disabledHours={() => {
                                            // Giới hạn giờ từ 7h đến 22h
                                            const disabledHours = [];
                                            for (let i = 0; i < 7; i++) {
                                                disabledHours.push(i);
                                            }
                                            for (let i = 23; i < 24; i++) {
                                                disabledHours.push(i);
                                            }
                                            return disabledHours;
                                        }}
                                        disabledMinutes={(selectedHour) => {
                                            // Lấy thời gian hiện tại
                                            const currentTime = new Date();
                                            const currentHour = currentTime.getHours();
                                            const currentMinute = currentTime.getMinutes();

                                            // Nếu giờ được chọn là giờ hiện tại, chỉ chặn các phút nhỏ hơn phút hiện tại
                                            if (form.getFieldValue('booking_date')?.isSame(moment(), 'day') && selectedHour === currentHour) {
                                                const disabledMinutes = [];
                                                for (let i = 0; i < currentMinute; i++) {
                                                    disabledMinutes.push(i);
                                                }
                                                return disabledMinutes;
                                            }

                                            // Nếu giờ được chọn lớn hơn giờ hiện tại, không chặn bất kỳ phút nào
                                            return [];
                                        }}
                                        minuteStep={30} // Bước nhảy của phút
                                    />

                                </Form.Item>

                                <Form.Item
                                    name="end_time"
                                    label="Giờ kết thúc"
                                    rules={[
                                        {
                                            required: true,
                                            message: 'Vui lòng chọn giờ kết thúc!',
                                        },
                                    ]}
                                    style={{ marginBottom: 10 }}
                                >


                                    <TimePicker
    style={{ width: '100%' }}
    format="HH:mm"
    minuteStep={30}
    onChange={(time) => {
        if (time && time.hour() >= 16) {
            notification.warning({
                message: "Giờ cao điểm",
                description: "Khung giờ từ 16h trở đi sẽ phụ thu thêm 25% giá thuê sân.",
            });
        }
    }}
    disabledHours={() => {
        const disabledHours = [];
        for (let i = 0; i < 7; i++) disabledHours.push(i);
        for (let i = 23; i < 24; i++) disabledHours.push(i);
        return disabledHours;
    }}
    disabledMinutes={(selectedHour) => {
        const currentTime = new Date();
        const currentHour = currentTime.getHours();
        const currentMinute = currentTime.getMinutes();

        if (form.getFieldValue('booking_date')?.isSame(moment(), 'day') && selectedHour === currentHour) {
            const disabledMinutes = [];
            for (let i = 0; i < currentMinute; i++) {
                disabledMinutes.push(i);
            }
            return disabledMinutes;
        }
        return [];
    }}
/>
                                   
                                </Form.Item>

                                <Form.Item
                                    name="payment_method"
                                    label="Phương thức thanh toán"
                                    style={{ marginBottom: 10 }}
                                >
                                    <Select style={{ width: '100%' }}>
                                        <Select.Option value="Thanh toán VNPAY">Thanh toán VNPAY</Select.Option>
                                        {/* <Select.Option value="Chuyển khoản">Chuyển khoản</Select.Option> */}
                                    </Select>
                                </Form.Item>




                            </Spin>
                        </Form>
                    </Modal>




                    <Modal
    title="Đặt dịch vụ tại sân"
    visible={openServiceModal}
    onCancel={() => {
        setOpenServiceModal(false);
        setSelectedService(null);
        setServiceQuantity(1);
    }}
    footer={null}
    width={700}
>
    {serviceList.length === 0 ? (
        <p>Chủ sân chưa thêm dịch vụ.</p>
    ) : (
        serviceList.map((service) => (
            <Card key={service.id} style={{ marginBottom: 12 }}>
                <Row gutter={12} align="middle">
                    <Col span={6}>
                        <img
                            src={service.image}
                            alt=""
                            style={{ width: "100%", borderRadius: 8 }}
                        />
                    </Col>

                    <Col span={12}>
                        <h3>{service.name}</h3>
                        <p>Loại: {service.product_type_name}</p>
                        <p>
                            Giá:{" "}
                            <strong>
                                {Number(service.price).toLocaleString("vi-VN")}đ
                            </strong>
                        </p>
                    </Col>

                    <Col span={6}>
                        <Input
                            type="number"
                            min={1}
                            value={
                                selectedService?.id === service.id
                                    ? serviceQuantity
                                    : 1
                            }
                            onChange={(e) => {
                                setSelectedService(service);
                                setServiceQuantity(Number(e.target.value));
                            }}
                        />
                        <Button
                            type="primary"
                            block
                            style={{ marginTop: 8 }}
                            onClick={() => handleOrderService(service)}
                        >
                            Đặt
                        </Button>
                    </Col>
                </Row>
            </Card>
        ))
    )}
</Modal>

                </Card>
            </Spin>
        </div>
    );
};

export default ProductDetail;
