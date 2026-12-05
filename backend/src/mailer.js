import nodemailer from 'nodemailer';

export function createMailer(env = process.env) {
  if (!env.SMTP_HOST || !env.SMTP_USER || !env.SMTP_PASSWORD || env.SMTP_PASSWORD === 'CHANGE_ME') return null;
  const port = Number(env.SMTP_PORT || 465);
  if (![465, 587].includes(port)) throw new Error('SMTP_PORT cần là 465 hoặc 587.');
  const transport = nodemailer.createTransport({ host: env.SMTP_HOST, port, secure: port === 465,
    requireTLS: port === 587, auth: { user: env.SMTP_USER, pass: env.SMTP_PASSWORD },
    connectionTimeout: 10000, greetingTimeout: 10000, socketTimeout: 15000,
    disableFileAccess: true, disableUrlAccess: true, logger: false, debug: false });
  const from = env.SMTP_FROM || env.SMTP_USER;
  return {
    verify: () => transport.verify(),
    sendReset: (email, code) => transport.sendMail({ from, to: email, subject: 'Mã khôi phục mật khẩu FoodieGo',
      text: `Mã khôi phục FoodieGo của bạn: ${code}\n\nMã có hiệu lực 10 phút, chỉ dùng một lần. Nhập mã trong ứng dụng để đặt mật khẩu mới. Nếu bạn không yêu cầu, hãy bỏ qua email này. Không chia sẻ mã cho người khác.` }),
    sendChanged: email => transport.sendMail({ from, to: email, subject: 'Mật khẩu FoodieGo đã được thay đổi',
      text: 'Mật khẩu FoodieGo của bạn vừa được thay đổi. Các phiên đăng nhập cũ đã được thu hồi. Nếu không phải bạn thực hiện, hãy dùng Quên mật khẩu để khôi phục tài khoản.' })
  };
}
