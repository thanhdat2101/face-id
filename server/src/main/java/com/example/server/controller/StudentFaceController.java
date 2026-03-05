package com.example.server.controller;

import com.example.server.dto.StudentFaceRegisterRequest;
import com.example.server.entity.EntityFaceEmbeddings;
import com.example.server.entity.EntityStudents;
import com.example.server.repository.RepositoryFaceEmbeddings;
import com.example.server.repository.RepositoryStudents;
import com.example.server.service.FaceRecognitionService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.bytedeco.opencv.opencv_core.Mat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@RestController
@RequestMapping("/api/studentface")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class StudentFaceController {

    private final RepositoryStudents studentRepository;
    private final RepositoryFaceEmbeddings faceEmbeddingRepository;

    // Tiêm (Inject) Service nhận diện khuôn mặt vào để dùng
    private final FaceRecognitionService faceService;

    @PostMapping("/register-with-face")
    @Transactional
    public ResponseEntity<?> registerWithFace(
            @RequestBody StudentFaceRegisterRequest request
    ) {

        // 1. Kiểm tra đầu vào
        if (request.getImages() == null || request.getImages().isEmpty()) {
            return ResponseEntity.badRequest().body("Chưa gửi ảnh khuôn mặt");
        }

        if (studentRepository.existsByStudentCode(request.getStudentCode())) {
            return ResponseEntity.badRequest().body("Mã sinh viên đã tồn tại");
        }

        // 2. Lưu thông tin sinh viên vào bảng students
        EntityStudents student = new EntityStudents();
        student.setStudentCode(request.getStudentCode());
        student.setFullName(request.getFullName());
        student.setAge(request.getAge());
        student.setClassName(request.getClassName());
        studentRepository.save(student);

        // 3. Xử lý từng ảnh gửi lên để lấy Embedding THẬT
        int successCount = 0;

        for (String base64Img : request.getImages()) {
            try {
                // A. Giải mã ảnh từ Base64 sang Mat (OpenCV)
                Mat image = faceService.decodeBase64ToMat(base64Img);

                // B. Tìm khuôn mặt trong ảnh
                Mat face = faceService.detectFace(image);

                if (face != null) {
                    // C. Dùng AI trích xuất đặc trưng (ra mảng số thực float[])
                    float[] embeddingVector = faceService.extractEmbedding(face);

                    if (embeddingVector != null) {
                        // D. Lưu vào database (Chuyển mảng số thành chuỗi String)
                        EntityFaceEmbeddings fe = new EntityFaceEmbeddings();
                        fe.setStudentCode(request.getStudentCode());
                        // Lưu chuỗi dạng "[0.1234, -0.5678, ...]"
                        fe.setEmbedding(Arrays.toString(embeddingVector));

                        faceEmbeddingRepository.save(fe);
                        successCount++;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                // Bỏ qua ảnh lỗi, tiếp tục ảnh sau
            }
        }

        if (successCount == 0) {
            // Nếu không lấy được khuôn mặt nào trong tất cả các ảnh gửi lên
            // Rollback (xóa sinh viên vừa tạo) để tránh rác data
            studentRepository.delete(student);
            return ResponseEntity.badRequest().body("❌ Không tìm thấy khuôn mặt rõ ràng trong ảnh gửi lên. Vui lòng chụp lại!");
        }

        return ResponseEntity.ok("✅ Đăng ký thành công! Đã lưu " + successCount + " dữ liệu khuôn mặt.");
    }
}