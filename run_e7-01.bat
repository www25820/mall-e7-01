@echo off
setlocal

REM ============================================================
REM  E7-01 order status QA - one-click runner
REM  Runs rule test + degradation test + comparison (real DB)
REM ============================================================

set "MVN=C:\Program Files\JetBrains\IntelliJ IDEA 2024.2.2\plugins\maven\lib\maven3\bin\mvn.cmd"
set "PROJECT=C:\Users\root\Downloads\mall-master\mall-master"

if not exist "%MVN%" set "MVN=mvn"

cd /d "%PROJECT%"
if errorlevel 1 (
    echo [ERROR] project dir not found: %PROJECT%
    pause
    exit /b 1
)

set "EV=%PROJECT%\evidence-e7"
if exist "%EV%" rmdir /s /q "%EV%"
mkdir "%EV%"

echo ============================================================
echo  [1/3] Run rule path test (expect 9 passed)
echo ============================================================
call "%MVN%" -B -pl mall-portal -am -DskipTests=false -Dtest=OrderStatusQaRuleServiceTest -Dsurefire.failIfNoSpecifiedTests=false test > "%EV%\1_rule_test.log" 2>&1
set "RULE_RC=%errorlevel%"
echo rule test exit code: %RULE_RC%

echo.
echo ============================================================
echo  [2/3] Run degradation test (expect 2 passed)
echo ============================================================
call "%MVN%" -B -pl mall-portal -am -DskipTests=false -Dtest=OrderStatusQaLlmServiceDegradationTest -Dsurefire.failIfNoSpecifiedTests=false test > "%EV%\2_degradation_test.log" 2>&1
set "DEG_RC=%errorlevel%"
echo degradation test exit code: %DEG_RC%

echo.
echo ============================================================
echo  [3/3] Run comparison (real MySQL; LLM degrades if no key)
echo ============================================================
call "%MVN%" -B -pl mall-portal -am -DskipTests=false -Dtest=OrderStatusQaComparisonRunner -Dsurefire.failIfNoSpecifiedTests=false test > "%EV%\3_comparison.log" 2>&1
set "CMP_RC=%errorlevel%"
echo comparison exit code: %CMP_RC%

echo.
echo ============================================================
echo  Summary
echo ============================================================
echo  rule test exit code:        %RULE_RC%   (0 = 9 passed)
echo  degradation test exit code: %DEG_RC%   (0 = 2 passed)
echo  comparison exit code:       %CMP_RC%
echo.
echo  Evidence files in: %EV%
echo    1_rule_test.log
echo    2_degradation_test.log
echo    3_comparison.log
echo ============================================================

pause
endlocal
