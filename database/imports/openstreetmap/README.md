# Bộ dữ liệu địa điểm ăn uống OpenStreetMap

Ảnh chụp truy vấn Overpass ngày 04/11/2026 cho ranh giới hành chính Đà Nẵng. Snapshot giữ nguyên 3.393 phần tử và toàn bộ tag gốc. CSV review giữ 2.707 địa điểm có tên và đường dẫn nguồn.

Nguồn © OpenStreetMap contributors. Dữ liệu phát hành theo ODbL-1.0. FoodieGo giữ OSM trong bảng riêng, ghi attribution trong giao diện và cung cấp phần này tại /api/open-data/openstreetmap.json. Khi phân phối bản sao database OSM, cung cấp chính phần đó theo ODbL. Snapshot là nơi mappers đã gắn thẻ, không bảo đảm bao phủ hết hoặc mọi địa điểm còn hoạt động.

Importer thêm 2.707 địa điểm có tên. Một bản khớp đúng tên và địa chỉ quán FoodieGo đã có được giữ trong bảng nguồn nhưng ẩn khỏi danh sách. Tên lặp có thể là các chi nhánh khác và được giữ nếu ID OSM khác nhau. Địa điểm không có tên bị loại khỏi giao diện để tránh thẻ không thể phân biệt.

Ảnh, giá và rating không được chép hoặc tạo giả. Giá để trống và không xuất hiện trong lọc ngân sách. Địa chỉ được ghép từ tag OSM; những mục thiếu số nhà/đường chỉ có thông tin mức khu vực. Một số địa điểm có tag giờ mở cửa và loại món.

Để áp dụng lại trên database localhost, chạy theo thứ tự trong backend:

1. `npm.cmd run migrate:openstreetmap`
2. `npm.cmd run import:openstreetmap`

Hai lệnh chạy lại được. Quán FoodieGo hiện có, review và yêu thích được giữ nguyên.
