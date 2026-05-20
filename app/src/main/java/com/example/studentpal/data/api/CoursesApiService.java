package com.example.studentpal.data.api;

import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.domain.model.EnrolledCourseModel;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface CoursesApiService {
    @GET("api/v1/courses")
    Call<List<CourseModel>> getCourses();

    @GET("api/v1/courses/{courseId}")
    Call<CourseModel> getCourse(@Path("courseId") String courseId);

    @GET("api/v1/progress/enrolled")
    Call<List<EnrolledCourseModel>> getEnrolledCourses();

    @POST("api/v1/progress/enroll")
    Call<EnrollResponse> enroll(@Body EnrollCourseRequest request);

    @POST("api/v1/courses")
    Call<CourseModel> createCourse(@Body CourseModel request);
}
