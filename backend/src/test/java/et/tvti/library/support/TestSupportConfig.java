package et.tvti.library.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

@TestConfiguration
@Import(TestTokens.class)
public class TestSupportConfig {}
