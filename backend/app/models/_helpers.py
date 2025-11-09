def enum_values(enum_cls):
    """Return enum values so SQLAlchemy uses lowercase DB values."""
    return [member.value for member in enum_cls]
