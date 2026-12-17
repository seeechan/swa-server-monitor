# 원격 서버 역할 컨테이너(계획서 6.5): 안에서 대상 서비스 X(9000)와 경량 에이전트(9100)를 함께 실행한다.
# 빌드 컨텍스트는 프로젝트 루트(docker-compose에서 context: .).
FROM python:3.12-slim
WORKDIR /app
RUN pip install --no-cache-dir psutil
COPY agent/agent.py /app/agent.py
COPY demo/target-service.py /app/target-service.py
ENV AGENT_TOKEN=demo-token
EXPOSE 9000 9100
# 대상 서비스(백그라운드) + 에이전트(포그라운드). 에이전트는 이 컨테이너의 자원을 보고한다.
CMD ["sh", "-c", "python /app/target-service.py --port 9000 & python /app/agent.py --port 9100"]
