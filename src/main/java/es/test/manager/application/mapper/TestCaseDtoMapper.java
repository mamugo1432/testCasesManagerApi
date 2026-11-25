package es.test.manager.application.mapper;

import es.test.manager.application.dto.testcase.TagResponse;
import es.test.manager.application.dto.testcase.TestCaseDetailResponse;
import es.test.manager.application.dto.testcase.TestCaseStepResponse;
import es.test.manager.application.dto.testcase.TestCaseSummaryResponse;
import es.test.manager.domain.model.Tag;
import es.test.manager.domain.model.TestCase;
import es.test.manager.domain.model.TestStep;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapping from the test case domain model to its public DTOs. The creation date is
 * formatted as {@code dd/MM/yyyy} and enums are rendered by name (RF-021 a RF-031, RF-044, RF-063).
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TestCaseDtoMapper {

    @Mapping(target = "createdAt", dateFormat = "dd/MM/yyyy")
    TestCaseSummaryResponse toSummary(TestCase testCase);

    @Mapping(target = "createdAt", dateFormat = "dd/MM/yyyy")
    TestCaseDetailResponse toDetail(TestCase testCase);

    List<TestCaseSummaryResponse> toSummaries(List<TestCase> testCases);

    TagResponse toTagResponse(Tag tag);

    TestCaseStepResponse toStepResponse(TestStep testStep);
}
