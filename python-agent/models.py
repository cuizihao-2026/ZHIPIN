from sqlalchemy import Column, Integer, BigInteger, String, Text, DateTime, SmallInteger
from database import Base


class Job(Base):
    __tablename__ = "job"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    employer_id = Column(BigInteger)
    title = Column(String(100))
    description = Column(Text)
    skills = Column(Text)
    experience = Column(String(20))
    education = Column(String(20))
    salary_min = Column(Integer)
    salary_max = Column(Integer)
    location = Column(String(200))
    status = Column(SmallInteger, default=1)
    deleted = Column(SmallInteger, default=0)
    created_at = Column(DateTime)
    updated_at = Column(DateTime)


class JobApplication(Base):
    __tablename__ = "job_application"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    jobseeker_id = Column(BigInteger)
    job_id = Column(BigInteger)
    employer_id = Column(BigInteger)
    resume_id = Column(BigInteger)
    status = Column(SmallInteger, default=1)
    employer_note = Column(String(500))
    interview_time = Column(DateTime)
    deleted = Column(SmallInteger, default=0)
    created_at = Column(DateTime)
    updated_at = Column(DateTime)


class Resume(Base):
    __tablename__ = "resume"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    user_id = Column(BigInteger)
    original_filename = Column(String(255))
    file_url = Column(String(500))
    file_size = Column(BigInteger, default=0)
    content = Column(Text)
    name = Column(String(100))
    email = Column(String(200))
    phone = Column(String(20))
    experience = Column(String(50))
    summary = Column(Text)
    skills = Column(Text)
    status = Column(String(20), default='已上传')
    created_at = Column(DateTime)


class Employer(Base):
    __tablename__ = "employer"

    id = Column(BigInteger, primary_key=True, autoincrement=True)
    password = Column(String(255))
    phone = Column(String(20))
    email = Column(String(200))
    avatar = Column(Text)
    company_name = Column(String(100))
    credit_code = Column(String(50))
    industry = Column(String(50))
    scale = Column(String(50))
    city = Column(String(50))
    address = Column(String(200))
    description = Column(Text)
    contact_name = Column(String(50))
    contact_position = Column(String(50))
    website = Column(String(200))
    logo = Column(Text)
    status = Column(SmallInteger, default=1)
    deleted = Column(SmallInteger, default=0)
    created_at = Column(DateTime)
    updated_at = Column(DateTime)
